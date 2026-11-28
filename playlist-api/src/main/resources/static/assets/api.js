// Cliente HTTP de la API de listas (DECISIONES.md §2, §6 y §9).
//
// Reglas de seguridad del front:
// - Las credenciales viven SOLO en esta variable de módulo (memoria del navegador). Nunca se escriben en
//   localStorage, sessionStorage ni cookies, y no se guardan en el estado reactivo de Vue. Al recargar la página se
//   pierden y hay que volver a iniciar sesión.
// - Cada petición lleva Authorization: Basic y X-Requested-With: XMLHttpRequest (con esta cabecera la API omite
//   WWW-Authenticate en el 401 y el navegador no muestra su ventana nativa de login).
// - credentials: 'omit': el navegador no adjunta cookies ni credenciales Basic que tuviera en caché; solo viaja la
//   cabecera que se construye aquí.

let credenciales = null; // { usuario: string, cabecera: string } o null

/** Codifica "usuario:clave" en Base64 sobre UTF-8 (btoa solo admite Latin-1). */
function base64Utf8(texto) {
  const bytes = new TextEncoder().encode(texto);
  let binario = '';
  for (const b of bytes) {
    binario += String.fromCharCode(b);
  }
  return btoa(binario);
}

export function iniciarSesion(usuario, clave) {
  credenciales = { usuario, cabecera: 'Basic ' + base64Utf8(usuario + ':' + clave) };
}

export function cerrarSesion() {
  credenciales = null;
}

/** Ruta relativa al documento (funciona también si la app se sirve bajo un context path). */
export const RUTA_LISTAS = 'lists';

/** El nombre viaja en la ruta: siempre codificado con encodeURIComponent. */
export function rutaLista(nombre) {
  return RUTA_LISTAS + '/' + encodeURIComponent(nombre);
}

/**
 * Hace la petición y devuelve un resumen. Los errores de red (servidor caído) se propagan como excepción para que
 * quien llama los muestre; no se silencian.
 */
export async function peticion(metodo, ruta, cuerpo) {
  const cabeceras = {
    'X-Requested-With': 'XMLHttpRequest',
    Accept: 'application/json, application/problem+json',
  };
  if (credenciales) {
    cabeceras.Authorization = credenciales.cabecera;
  }
  const opciones = {
    method: metodo,
    headers: cabeceras,
    credentials: 'omit',
    cache: 'no-store',
    redirect: 'error',
  };
  if (cuerpo !== undefined) {
    cabeceras['Content-Type'] = 'application/json';
    opciones.body = JSON.stringify(cuerpo);
  }

  const url = new URL(ruta, document.baseURI);
  const respuesta = await fetch(url, opciones);
  const tipo = respuesta.headers.get('Content-Type') || '';

  let datos = null;
  let cuerpoIlegible = false;
  if (respuesta.status !== 204 && /json/i.test(tipo)) {
    try {
      datos = await respuesta.json();
    } catch (error) {
      // Cuerpo anunciado como JSON pero no parseable: se informa a quien llama en lugar de ocultarlo.
      cuerpoIlegible = true;
      console.warn('Respuesta JSON ilegible en', metodo, url.pathname, error);
    }
  }

  return {
    metodo,
    ruta: url.pathname,
    estado: respuesta.status,
    ok: respuesta.ok,
    location: respuesta.headers.get('Location'),
    tipo,
    datos,
    cuerpoIlegible,
  };
}
