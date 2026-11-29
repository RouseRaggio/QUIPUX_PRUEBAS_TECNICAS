# Arquitectura

Paquete base `com.prueba.playlist`. Fuente de verdad de las decisiones: `docs/DECISIONES.md` (§3 capas, §4 datos, §6
seguridad). Los diagramas se basan en el código real.

## 1. Capas

```mermaid
flowchart LR
  cliente([Cliente HTTP / front Vue]) --> seg

  subgraph seg[security]
    cadenas["SecurityConfig<br/>3 SecurityFilterChain + Basic + BCrypt"]
    problema["EntradaNoAutenticada 401<br/>AccesoDenegado 403<br/>RespuestaProblema"]
  end

  seg --> web

  subgraph web[web]
    ctrl[ListaReproduccionController]
    err[ManejadorErrores]
  end

  subgraph service[service]
    svc["ListaReproduccionService<br/>@Transactional"]
    map[ListaReproduccionMapper]
  end

  subgraph repository[repository]
    repo[ListaReproduccionRepository]
  end

  subgraph domain[domain]
    ent["ListaReproduccion, Cancion"]
  end

  dto[["dto<br/>ListaReproduccionDto, CancionDto"]]

  web --> service
  service --> repository
  repository --> domain
  service --> domain
  web -.usa.-> dto
  service -.usa.-> dto
  repository --> bd[(H2 en memoria)]
```

Reglas: el controlador no importa `domain` ni `repository`; el servicio devuelve DTOs y el mapeo entidad a DTO vive en
`service`. `security` no contiene lógica de negocio. `config/OpenApiConfig` solo describe el contrato (OpenAPI).

Las tres cadenas de seguridad (`SecurityConfig`):

| Orden | Alcance | Regla |
| --- | --- | --- |
| 1 | consola H2 (solo perfil `dev`) | `ADMIN` |
| 2 | `/lists`, `/lists/**` | `GET` USER o ADMIN; `POST` y `DELETE` ADMIN; resto `denyAll()`; CSRF desactivado solo aquí |
| 3 | `/**` | públicos: cascarón del front, `/error`, `/v3/api-docs/**`, `/swagger-ui/**`, `/swagger-ui.html`; resto `denyAll()` |

## 2. Modelo entidad-relación

`Cancion` no tiene referencia de vuelta a la lista: la relación es `@OneToMany` unidireccional con
`@JoinColumn(name = "lista_id")` y `@OrderColumn(name = "posicion")`.

```mermaid
erDiagram
  LISTA_REPRODUCCION ||--o{ CANCION : contiene
  LISTA_REPRODUCCION {
    bigint id PK "IDENTITY"
    varchar_100 nombre "NOT NULL, UNIQUE uk_lista_nombre"
    varchar_500 descripcion "NULL"
  }
  CANCION {
    bigint id PK "IDENTITY"
    bigint lista_id FK "NOT NULL"
    int posicion "orden en la lista (OrderColumn)"
    varchar_200 titulo
    varchar_200 artista
    varchar_200 album
    varchar_10 anno "cadena, como en el contrato"
    varchar_200 genero
  }
```

`posicion` no es NOT NULL ni forma parte de una restricción UNIQUE: Hibernate inserta la canción con `lista_id` y
después escribe `posicion` con un UPDATE (DECISIONES.md §4). El esquema lo genera `ddl-auto=create-drop`.

## 3. Secuencia de `POST /lists` con seguridad

```mermaid
sequenceDiagram
  autonumber
  actor C as Cliente
  participant F as Cadena 2 (Basic, /lists)
  participant K as ListaReproduccionController
  participant V as Validación (@Valid)
  participant S as ListaReproduccionService
  participant R as ListaReproduccionRepository
  participant H as ManejadorErrores

  C->>F: POST /lists + Authorization Basic + JSON
  alt sin credenciales o inválidas
    F-->>C: 401 problem+json (EntradaNoAutenticada)
  else rol USER (no ADMIN)
    F-->>C: 403 problem+json (AccesoDenegado)
  else ADMIN
    F->>K: crear(dto) (consumes application/json)
    Note over K: Content-Type distinto de JSON: 415 (lo da Spring MVC)
    K->>V: validar ListaReproduccionDto
    alt nombre inválido o cuerpo mal formado
      V-->>H: MethodArgumentNotValidException / HttpMessageNotReadableException
      H-->>C: 400 problem+json (con mapa errores si es validación)
    else válido
      K->>S: crear(dto)
      S->>R: existsByNombre(nombre)
      alt ya existe
        S-->>H: ListaDuplicadaException
        H-->>C: 409 problem+json
      else libre
        S->>R: saveAndFlush(entidad)
        alt violación de uk_lista_nombre (carrera)
          R-->>S: DataIntegrityViolationException
          S-->>H: ListaDuplicadaException
          H-->>C: 409 problem+json
        else guardada
          R-->>S: entidad
          S-->>K: ListaReproduccionDto
          K-->>C: 201 Created + Location /lists/{nombre} codificada + cuerpo
        end
      end
    end
  end
```
