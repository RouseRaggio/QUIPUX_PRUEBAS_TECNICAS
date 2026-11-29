// Front de la API de listas (DECISIONES.md §9, ADR-09). Vue 3 global vendorizado en /vendor/vue/.
// Sin v-html ni innerHTML: todo dato de la API se muestra con interpolación {{ }}, que Vue escapa.
import * as api from './api.js';

const { createApp, ref, reactive, computed, nextTick, isRef } = window.Vue;

const CAMPOS_CANCION = [
  { clave: 'titulo', etiqueta: 'Título', max: 200 },
  { clave: 'artista', etiqueta: 'Artista', max: 200 },
  { clave: 'album', etiqueta: 'Álbum', max: 200 },
  { clave: 'anno', etiqueta: 'Año', max: 10 },
  { clave: 'genero', etiqueta: 'Género', max: 200 },
];

// Tomcat no envía la frase de estado (statusText llega vacío): se muestra la del RFC 9110.
const TEXTO_ESTADO = {
  200: 'OK', 201: 'Created', 204: 'No Content', 400: 'Bad Request', 401: 'Unauthorized', 403: 'Forbidden',
  404: 'Not Found', 409: 'Conflict', 415: 'Unsupported Media Type', 500: 'Internal Server Error',
};

// Mismas restricciones que el backend (ADR-05): esos nombres no pueden viajar en la URL. \x00-\x1F y \x7F son los
// controles que cubre \p{Cntrl} en Java (solo ASCII).
const NOMBRE_NO_TRANSPORTABLE = /[/\\%;\x00-\x1F\x7F\u2028\u2029]/;

const ERRORES_CANCION = /^canciones\[(\d+)\](?:\.(\w+))?$/;

// --- Presentación (solo afecta a cómo se pinta, no a la lógica) ------------------------------------------------------

/** Clase de color del código HTTP en la barra de estado: 2xx/3xx éxito, 4xx aviso, 5xx o sin respuesta error. */
function claseEstado(estado) {
  if (estado === null || estado >= 500) return 'estado--error';
  if (estado >= 400) return 'estado--aviso';
  return 'estado--ok';
}

function cuentaCanciones(n) {
  return n + (n === 1 ? ' canción' : ' canciones');
}

// Orden aproximado al del backend (ORDER BY nombre); "Actualizar" trae el orden exacto del servidor.
function compararPorNombre(a, b) {
  if (a.nombre < b.nombre) return -1;
  return a.nombre > b.nombre ? 1 : 0;
}

createApp({
  setup() {
    // --- Estado ---------------------------------------------------------------------------------------------------
    const usuario = ref(null); // solo el nombre, para mostrarlo; la clave nunca se guarda en estado reactivo
    const login = reactive({ usuario: '', clave: '', error: '', enviando: false });
    const anuncio = reactive({ texto: '', tipo: 'info' });
    const ultima = ref(null);

    const listas = ref([]);
    const cargandoListas = ref(false);
    const errorListas = ref('');

    let siguienteId = 0;
    const formulario = reactive({ nombre: '', descripcion: '', canciones: [] });
    const errores = ref({});
    const errorFormulario = ref('');
    const enviando = ref(false);

    const busqueda = reactive({ nombre: '', error: '', enviando: false });
    const detalle = ref(null);

    const aBorrar = ref(null);
    let disparadorBorrado = null;

    // Referencias a elementos (para gestionar el foco)
    const campoUsuario = ref(null);
    const campoClave = ref(null);
    const tituloListas = ref(null);
    const resumenErrores = ref(null);
    const dialogoBorrado = ref(null);
    const botonCancelarBorrado = ref(null);
    const tituloDetalle = ref(null);
    const campoBusqueda = ref(null);

    // --- Utilidades -----------------------------------------------------------------------------------------------
    function anunciar(texto, tipo = 'info') {
      anuncio.texto = texto;
      anuncio.tipo = tipo;
    }

    function enfocar(elemento) {
      nextTick(() => {
        const el = isRef(elemento) ? elemento.value : elemento;
        if (el && typeof el.focus === 'function') {
          el.focus();
        }
      });
    }

    function describirProblema(r) {
      if (r.datos && typeof r.datos.detail === 'string' && r.datos.detail) {
        return r.datos.detail;
      }
      if (r.estado === 400 && !r.datos) {
        // Rechazos previos a Spring MVC (firewall) salen sin problem+json (DECISIONES.md §2.2).
        return 'La petición fue rechazada (400) sin detalle.';
      }
      return 'Error HTTP ' + r.estado + (TEXTO_ESTADO[r.estado] ? ' ' + TEXTO_ESTADO[r.estado] : '') + '.';
    }

    /** Envuelve api.peticion: registra la última petición y gestiona 401 y errores de red. Devuelve null si no hubo respuesta. */
    async function llamar(metodo, ruta, cuerpo) {
      const pathname = new URL(ruta, document.baseURI).pathname;
      anunciar(''); // un mensaje de la acción anterior no debe quedar junto al resultado de esta
      try {
        const r = await api.peticion(metodo, ruta, cuerpo);
        ultima.value = {
          metodo,
          ruta: r.ruta,
          estado: r.estado,
          texto: TEXTO_ESTADO[r.estado] || '',
          location: r.location,
        };
        if (r.estado === 401 && usuario.value) {
          cerrarSesion('La sesión ya no es válida (401). Vuelve a iniciar sesión.');
        }
        return r;
      } catch (error) {
        console.error('Fallo de red en', metodo, pathname, error);
        ultima.value = { metodo, ruta: pathname, estado: null, texto: 'sin respuesta (error de red)', location: null };
        return null;
      }
    }

    // --- Sesión ---------------------------------------------------------------------------------------------------
    async function entrar() {
      login.error = '';
      if (!login.usuario || !login.clave) {
        login.error = 'Escribe el usuario y la contraseña.';
        enfocar(login.usuario ? campoClave : campoUsuario);
        return;
      }
      login.enviando = true;
      api.iniciarSesion(login.usuario, login.clave);
      login.clave = '';
      const r = await llamar('GET', api.RUTA_LISTAS);
      login.enviando = false;
      if (r && r.estado === 200) {
        usuario.value = login.usuario;
        listas.value = Array.isArray(r.datos) ? r.datos : [];
        anunciar('Sesión iniciada como ' + login.usuario + '. ' + listas.value.length + ' lista(s).', 'exito');
        enfocar(tituloListas);
        return;
      }
      api.cerrarSesion();
      if (!r) {
        login.error = 'No se pudo conectar con la API.';
      } else if (r.estado === 401) {
        login.error = 'Usuario o contraseña incorrectos.';
      } else {
        login.error = describirProblema(r);
      }
      enfocar(campoClave);
    }

    function cerrarSesion(motivo) {
      api.cerrarSesion();
      usuario.value = null;
      listas.value = [];
      detalle.value = null;
      errores.value = {};
      errorFormulario.value = '';
      errorListas.value = '';
      busqueda.nombre = '';
      busqueda.error = '';
      reiniciarFormulario();
      login.error = typeof motivo === 'string' ? motivo : '';
      anunciar(typeof motivo === 'string' ? motivo : 'Sesión cerrada.', typeof motivo === 'string' ? 'error' : 'info');
      enfocar(campoUsuario);
    }

    // --- Listado --------------------------------------------------------------------------------------------------
    async function cargarListas() {
      cargandoListas.value = true;
      errorListas.value = '';
      const r = await llamar('GET', api.RUTA_LISTAS);
      cargandoListas.value = false;
      if (!r) {
        errorListas.value = 'No se pudo conectar con la API.';
      } else if (r.estado === 200) {
        listas.value = Array.isArray(r.datos) ? r.datos : [];
        anunciar('Listado actualizado: ' + listas.value.length + ' lista(s).');
      } else if (r.estado !== 401) {
        errorListas.value = describirProblema(r);
      }
    }

    async function verDetalle(nombre) {
      const r = await llamar('GET', api.rutaLista(nombre));
      if (!r) {
        anunciar('No se pudo conectar con la API.', 'error');
      } else if (r.estado === 200) {
        detalle.value = r.datos;
        anunciar('Mostrando la lista ' + r.datos.nombre + '.');
        enfocar(tituloDetalle);
      } else if (r.estado !== 401) {
        detalle.value = null;
        anunciar(describirProblema(r), 'error');
      }
    }

    // --- Búsqueda por nombre --------------------------------------------------------------------------------------
    async function buscar() {
      busqueda.error = '';
      const nombre = busqueda.nombre;
      if (!nombre.trim()) {
        busqueda.error = 'Escribe un nombre para buscar.';
        enfocar(campoBusqueda);
        return;
      }
      if (NOMBRE_NO_TRANSPORTABLE.test(nombre) || nombre === '.' || nombre === '..') {
        busqueda.error = 'Ese nombre no puede existir: no admite / \\ % ; ni caracteres de control, ni ser "." o "..".';
        enfocar(campoBusqueda);
        return;
      }
      busqueda.enviando = true;
      const r = await llamar('GET', api.rutaLista(nombre));
      busqueda.enviando = false;
      if (!r) {
        busqueda.error = 'No se pudo conectar con la API.';
      } else if (r.estado === 200) {
        detalle.value = r.datos;
        anunciar('Encontrada la lista ' + r.datos.nombre + '.', 'exito');
        enfocar(tituloDetalle);
        return;
      } else if (r.estado !== 401) {
        detalle.value = null;
        busqueda.error = describirProblema(r);
      }
      enfocar(campoBusqueda);
    }

    // --- Creación -------------------------------------------------------------------------------------------------
    function cancionVacia() {
      siguienteId += 1;
      return { _id: siguienteId, titulo: '', artista: '', album: '', anno: '', genero: '' };
    }

    function reiniciarFormulario() {
      formulario.nombre = '';
      formulario.descripcion = '';
      formulario.canciones = [];
    }

    function agregarCancion() {
      formulario.canciones.push(cancionVacia());
      const i = formulario.canciones.length - 1;
      nextTick(() => enfocar(document.getElementById(idCampo('canciones[' + i + '].titulo'))));
    }

    function quitarCancion(indice) {
      formulario.canciones.splice(indice, 1);
      // Los índices cambian: los errores de canciones ya no corresponden a los campos.
      const restantes = {};
      for (const [clave, mensaje] of Object.entries(errores.value)) {
        if (!clave.startsWith('canciones')) {
          restantes[clave] = mensaje;
        }
      }
      errores.value = restantes;
      anunciar('Canción ' + (indice + 1) + ' quitada. Quedan ' + formulario.canciones.length + '.');
      enfocar(document.getElementById('boton-agregar-cancion'));
    }

    async function crear() {
      errores.value = {};
      errorFormulario.value = '';
      enviando.value = true;
      const cuerpo = {
        nombre: formulario.nombre, // tal cual: el backend no recorta espacios y valida (DECISIONES.md §2.1)
        descripcion: formulario.descripcion === '' ? null : formulario.descripcion,
        canciones: formulario.canciones.map((c) => ({
          titulo: c.titulo, artista: c.artista, album: c.album, anno: c.anno, genero: c.genero,
        })),
      };
      const r = await llamar('POST', api.RUTA_LISTAS, cuerpo);
      enviando.value = false;
      if (!r) {
        errorFormulario.value = 'No se pudo conectar con la API.';
        enfocar(resumenErrores);
        return;
      }
      if (r.estado === 201) {
        const creada = r.datos;
        reiniciarFormulario();
        // Se actualiza el listado en local (no con otro GET) para que el panel siga mostrando el 201 y su Location.
        listas.value = [...listas.value, creada].sort(compararPorNombre);
        anunciar('Lista ' + creada.nombre + ' creada (201). Location: ' + (r.location || '—'), 'exito');
        enfocar(document.getElementById('f-nombre'));
        return;
      }
      if (r.estado === 401) {
        return;
      }
      errorFormulario.value = describirProblema(r);
      if (r.estado === 400 && r.datos && r.datos.errores && typeof r.datos.errores === 'object') {
        errores.value = r.datos.errores;
      } else if (r.estado === 409) {
        errores.value = { nombre: r.datos && r.datos.detail ? r.datos.detail : 'ya existe una lista con ese nombre' };
      }
      enfocar(resumenErrores);
    }

    // Claves de "errores" → id del campo (incluye "canciones[0].titulo", "canciones[0]" y "canciones").
    function idCampo(clave) {
      if (clave === 'nombre') return 'f-nombre';
      if (clave === 'descripcion') return 'f-descripcion';
      const m = ERRORES_CANCION.exec(clave);
      if (m) {
        const campo = m[2] && CAMPOS_CANCION.some((c) => c.clave === m[2]) ? m[2] : 'titulo';
        return 'f-c' + m[1] + '-' + campo;
      }
      return 'boton-agregar-cancion';
    }

    function idError(clave) {
      return 'e-' + clave.replace(/[^A-Za-z0-9]/g, '-');
    }

    function etiquetaCampo(clave) {
      if (clave === 'nombre') return 'Nombre';
      if (clave === 'descripcion') return 'Descripción';
      if (clave === 'canciones') return 'Canciones';
      const m = ERRORES_CANCION.exec(clave);
      if (m) {
        const campo = CAMPOS_CANCION.find((c) => c.clave === m[2]);
        return 'Canción ' + (Number(m[1]) + 1) + (campo ? ' · ' + campo.etiqueta : '');
      }
      return clave;
    }

    function error(clave) {
      return Object.prototype.hasOwnProperty.call(errores.value, clave) ? errores.value[clave] : '';
    }

    function erroresCancion(indice) {
      return error('canciones[' + indice + ']');
    }

    function irACampo(clave) {
      enfocar(document.getElementById(idCampo(clave)));
    }

    const listaErrores = computed(() => Object.entries(errores.value));

    // --- Borrado con confirmación (diálogo nativo: atrapa el foco y se cierra con Esc) ----------------------------
    function pedirBorrado(nombre, evento) {
      aBorrar.value = nombre;
      disparadorBorrado = evento.currentTarget;
      dialogoBorrado.value.showModal();
      enfocar(botonCancelarBorrado); // la opción segura recibe el foco
    }

    // El estado se limpia de forma síncrona (botón Cancelar, o evento "cancel" al pulsar Esc) y no en el evento
    // "close", que el navegador despacha en una tarea posterior: si el usuario reabría el diálogo antes de que llegara,
    // ese "close" tardío vaciaba el nombre y se llegó a enviar DELETE /lists/null (lo detectó la prueba E2E).
    function cancelarBorrado() {
      aBorrar.value = null;
      anunciar('Borrado cancelado.');
      if (dialogoBorrado.value.open) {
        dialogoBorrado.value.close();
      }
      enfocar(disparadorBorrado);
    }

    async function confirmarBorrado() {
      const nombre = aBorrar.value;
      if (nombre === null) {
        return;
      }
      aBorrar.value = null;
      dialogoBorrado.value.close();
      const r = await llamar('DELETE', api.rutaLista(nombre));
      if (!r) {
        anunciar('No se pudo conectar con la API.', 'error');
        enfocar(disparadorBorrado);
      } else if (r.estado === 204 || r.estado === 404) {
        // 404: otro cliente ya la borró. En ambos casos se quita en local (sin otro GET, para no tapar el panel).
        if (detalle.value && detalle.value.nombre === nombre) {
          detalle.value = null;
        }
        listas.value = listas.value.filter((l) => l.nombre !== nombre);
        if (r.estado === 204) {
          anunciar('Lista ' + nombre + ' eliminada (204).', 'exito');
        } else {
          anunciar(describirProblema(r) + ' Se quitó del listado.', 'error');
        }
        enfocar(tituloListas);
      } else if (r.estado !== 401) {
        anunciar(describirProblema(r), 'error');
        enfocar(disparadorBorrado);
      }
    }

    return {
      CAMPOS_CANCION, claseEstado, cuentaCanciones,
      usuario, login, anuncio, ultima,
      listas, cargandoListas, errorListas,
      formulario, errores, errorFormulario, enviando, listaErrores,
      busqueda, detalle, aBorrar,
      campoUsuario, campoClave, tituloListas, resumenErrores, dialogoBorrado, botonCancelarBorrado, tituloDetalle,
      campoBusqueda,
      entrar, cerrarSesion, cargarListas, verDetalle, buscar,
      agregarCancion, quitarCancion, crear,
      idCampo, idError, etiquetaCampo, error, erroresCancion, irACampo,
      pedirBorrado, cancelarBorrado, confirmarBorrado,
    };
  },
}).mount('#app');
