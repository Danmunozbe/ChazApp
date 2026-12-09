/* ChazApp: pantalla única para comprador y vendedor. */
(function () {
    'use strict';

    const INTERVALO = Number(document.body.dataset.intervalo) || 5000;
    const CANTIDAD_MAXIMA = 20;
    const $ = (id) => document.getElementById(id);
    const precio = (valor) => '$ ' + new Intl.NumberFormat('es-CO').format(valor);
    const esMutacion = (metodo) => !['GET', 'HEAD', 'OPTIONS'].includes(metodo);
    let csrf = null;
    let modo = null;
    let temporizador = null;
    let generacionRefresco = 0;
    // sessionStorage es propio de cada pestaña: marca que el panel de vendedor se abrió en esta.
    const CLAVE_VENDEDOR_PESTANA = 'chazapp-vendedor-en-pestana';
    const AVISO_SESION_ABIERTA = 'No se pudo cerrar la sesión de vendedor; se reintentará automáticamente.';

    async function obtenerCsrf() {
        if (csrf) return csrf;
        const resp = await fetch('/api/auth/csrf', { credentials: 'same-origin', cache: 'no-store' });
        if (!resp.ok) throw new Error('No se pudo iniciar la sesión segura.');
        csrf = await resp.json();
        return csrf;
    }

    async function api(url, opciones) {
        const opts = Object.assign({ cache: 'no-store', credentials: 'same-origin' }, opciones || {});
        const metodo = (opts.method || 'GET').toUpperCase();
        opts.headers = Object.assign({}, opts.headers || {});
        if (esMutacion(metodo)) {
            const token = await obtenerCsrf();
            opts.headers[token.headerName] = token.token;
        }
        const resp = await fetch(url, opts);
        let datos = null;
        try { datos = await resp.json(); } catch (e) { /* respuesta sin JSON */ }
        if (!resp.ok) {
            const error = new Error((datos && datos.mensaje) || ('HTTP ' + resp.status));
            error.status = resp.status;
            error.datos = datos;
            throw error;
        }
        return datos;
    }

    function programarRefresco(fn) {
        cancelarRefresco();
        const generacion = generacionRefresco;
        const ciclo = async () => {
            try { await fn(); }
            finally { if (generacion === generacionRefresco) temporizador = setTimeout(ciclo, INTERVALO); }
        };
        temporizador = setTimeout(ciclo, INTERVALO);
    }

    // También invalida el ciclo que esté esperando una respuesta, para que no se vuelva a programar.
    function cancelarRefresco() {
        generacionRefresco++;
        clearTimeout(temporizador);
        temporizador = null;
    }

    function marcarEstado(texto, error) {
        $('estado-refresco').textContent = texto;
        $('estado-refresco').parentElement.classList.toggle('error', Boolean(error));
    }

    $('estado-intervalo').textContent = 'Actualización cada ' + (INTERVALO / 1000) + ' s';

    // ==================== COMPRADOR ====================
    const comprador = {
        productos: new Map(),
        carrito: [],
        enviando: false,
        datosChazas: [],          // Guarda [{ chaza, menu }, ...]
        chazaSeleccionadaId: null // null = viendo catálogo; número/id = viendo menú de esa chaza
    };
    const CLAVE_SEGUIMIENTOS = 'chazapp-seguimientos';

    async function entrarComprador() {
        comprador.chazaSeleccionadaId = null; // <-- Agregar esta línea
        const cierre = await salirDelModoVendedor();
        if (modo !== 'comprador') return;
        await Promise.all([cargarMenusComprador(), cargarSeguimientos()]);
        if (modo !== 'comprador') return;
        programarRefresco(refrescarComprador);
        if (cierre === false) marcarEstado(AVISO_SESION_ABIERTA, true);
        else marcarEstado((cierre ? 'Sesión de vendedor cerrada. ' : '') + 'Menús y pedidos actualizados');
    }

    async function refrescarComprador() {
        try {
            // Si el cierre de sesión falló al entrar (por ejemplo, sin conexión), se reintenta aquí.
            const sesionCerrada = !sessionStorage.getItem(CLAVE_VENDEDOR_PESTANA) || await cerrarSesionServidor();
            await Promise.all([cargarMenusComprador(), cargarSeguimientos()]);
            if (modo !== 'comprador') return;
            if (sesionCerrada) marcarEstado('Información actualizada a las ' + new Date().toLocaleTimeString('es-CO'));
            else marcarEstado(AVISO_SESION_ABIERTA, true);
        } catch (e) {
            if (modo === 'comprador') marcarEstado('No se pudo actualizar. Reintentando…', true);
        }
    }

    function dibujarVistaComprador() {
    const viendoDetalle = comprador.chazaSeleccionadaId !== null;
    $('vista-catalogo-chazas').hidden = viendoDetalle;
    $('vista-detalle-chaza').hidden = !viendoDetalle;

    if (!viendoDetalle) {
        const cont = $('chazas-comprador');
        cont.replaceChildren();
        comprador.datosChazas.forEach(({ chaza }) => {
            cont.append(construirTarjetaCatalogo(chaza));
        });
    } else {
        const encontrada = comprador.datosChazas.find((d) => d.chaza.id === comprador.chazaSeleccionadaId);
        if (encontrada) {
            const contDetalle = $('detalle-chaza-contenedor');
            contDetalle.replaceChildren(construirChaza(encontrada.chaza, encontrada.menu));
        } else {
            // Si la chaza desapareció, volvemos al catálogo
            comprador.chazaSeleccionadaId = null;
            dibujarVistaComprador();
        }
    }
}

    function construirTarjetaCatalogo(chaza) {
        const tarjeta = document.createElement('article');
        tarjeta.className = 'ventana chaza-tarjeta-visual';
        tarjeta.setAttribute('role', 'button');
        tarjeta.tabIndex = 0;

        const abrir = () => {
            comprador.chazaSeleccionadaId = chaza.id;
            dibujarVistaComprador();
            window.scrollTo({ top: 0, behavior: 'smooth' });
        };

        tarjeta.addEventListener('click', abrir);
        tarjeta.addEventListener('keydown', (e) => {
            if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); abrir(); }
        });

        // Imagen de la chaza (o respaldo si aún no tiene foto subida)
        const imgUrl = chaza.imagenUrl || '/img/unal_logo.png';
        const img = imagen(imgUrl, chaza.nombre, 'chaza-tarjeta-imagen');

        const cuerpo = document.createElement('div');
        cuerpo.className = 'chaza-tarjeta-info';
        cuerpo.append(
            texto('h2', chaza.nombre, 'chaza-tarjeta-titulo'),
            texto('p', chaza.ubicacion || 'Campus UNAL', 'chaza-ubicacion'),
            texto('span', 'Ver menú →', 'chaza-tarjeta-cta')
        );

        tarjeta.append(img, cuerpo);
        return tarjeta;
    }

    async function cargarMenusComprador() {
        const chazas = await api('/api/chazas');
        const menus = await Promise.all(chazas.map((c) => api('/api/chazas/' + c.id + '/menu')));

        comprador.productos.clear();
        comprador.datosChazas = chazas.map((chaza, i) => {
            const menu = menus[i];
            // Registramos todos los productos en el Map global para validar el carrito
            for (const categoria of menu.categorias) {
                for (const p of categoria.productos) {
                    comprador.productos.set(p.id, {
                        id: p.id, nombre: p.nombre, precio: p.precio, disponible: p.disponible,
                        chazaId: chaza.id, chazaNombre: chaza.nombre, retirado: false
                    });
                }
            }
            return { chaza, menu };
        });

        dibujarVistaComprador();

        // Validación de carrito intacta
        for (const item of comprador.carrito) {
            const actual = comprador.productos.get(item.id);
            if (actual) Object.assign(item, actual, { cantidad: item.cantidad, retirado: false });
            else { item.disponible = false; item.retirado = true; }
        }
        dibujarCarrito();
    }

    function construirChaza(chaza, menu) {
        const ventana = document.createElement('section');
        ventana.className = 'ventana chaza-bloque';
        const titulo = document.createElement('div');
        titulo.className = 'ventana-titulo chaza-encabezado';
        titulo.append(texto('span', chaza.nombre), texto('span', chaza.ubicacion, 'chaza-ubicacion'));
        ventana.append(titulo);
        if (chaza.imagenUrl) ventana.append(imagen(chaza.imagenUrl, chaza.nombre, 'banner-chico'));
        for (const categoria of menu.categorias) {
            ventana.append(texto('div', categoria.nombre, 'categoria-nombre'));
            const lista = document.createElement('ul');
            lista.className = 'lista-productos';
            categoria.productos.forEach((p) => lista.append(filaProducto(p, chaza)));
            ventana.append(lista);
        }
        return ventana;
    }

    function filaProducto(p, chaza) {
        const fila = document.createElement('li');
        fila.className = 'producto' + (p.disponible ? '' : ' agotado');
        if (p.imagenUrl) fila.append(imagen(p.imagenUrl, p.nombre, 'producto-miniatura'));
        const info = document.createElement('div');
        info.className = 'producto-info';
        info.append(texto('div', p.nombre, 'producto-nombre'),
                texto('div', p.descripcion || '', 'producto-descripcion'));
        const estado = texto('span', p.disponible ? 'Disponible' : 'Agotado',
                'estado ' + (p.disponible ? 'estado-ok' : 'estado-agotado'));
        const boton = botonAccion(p.disponible ? 'Agregar' : 'No disponible', () => agregarAlCarrito(p.id));
        boton.classList.add('agregar');
        boton.disabled = !p.disponible;
        const compra = document.createElement('div');
        compra.className = 'producto-compra';
        compra.append(texto('div', precio(p.precio), 'producto-precio'), estado, boton);
        fila.append(info, compra);
        comprador.productos.set(p.id, {
            id: p.id, nombre: p.nombre, precio: p.precio, disponible: p.disponible,
            chazaId: chaza.id, chazaNombre: chaza.nombre, retirado: false
        });
        return fila;
    }

    function agregarAlCarrito(id) {
        const p = comprador.productos.get(id);
        if (!p || !p.disponible) return;
        const item = comprador.carrito.find((i) => i.id === id);
        if (item) {
            if (item.cantidad >= CANTIDAD_MAXIMA) return mensajeCarrito('aviso', 'Máximo 20 unidades por producto.');
            item.cantidad++;
        } else comprador.carrito.push(Object.assign({}, p, { cantidad: 1 }));
        ocultarMensajeCarrito();
        dibujarCarrito();
    }

    function cambiarCantidad(id, delta) {
        const item = comprador.carrito.find((i) => i.id === id);
        if (!item || (delta > 0 && (!item.disponible || item.cantidad >= CANTIDAD_MAXIMA))) return;
        item.cantidad += delta;
        if (item.cantidad <= 0) comprador.carrito = comprador.carrito.filter((i) => i.id !== id);
        dibujarCarrito();
    }

    function dibujarCarrito() {
        const cont = $('carrito-grupos');
        cont.replaceChildren();
        const grupos = new Map();
        comprador.carrito.forEach((item) => {
            if (!grupos.has(item.chazaId)) grupos.set(item.chazaId, { nombre: item.chazaNombre, items: [] });
            grupos.get(item.chazaId).items.push(item);
        });
        let total = 0;
        const noValidos = [];
        grupos.forEach((grupo) => {
            const bloque = document.createElement('div');
            bloque.className = 'carrito-grupo';
            bloque.append(texto('div', grupo.nombre, 'carrito-grupo-titulo'));
            grupo.items.forEach((item) => {
                total += item.precio * item.cantidad;
                if (!item.disponible) noValidos.push(item.nombre);
                const fila = document.createElement('div');
                fila.className = 'carrito-item' + (item.disponible ? '' : ' agotado');
                const arriba = document.createElement('div');
                arriba.className = 'carrito-fila';
                arriba.append(texto('span', item.nombre, 'carrito-nombre'),
                        texto('span', precio(item.precio * item.cantidad)));
                const controles = document.createElement('div');
                controles.className = 'carrito-controles';
                controles.append(botonMini('−', () => cambiarCantidad(item.id, -1)),
                        texto('span', String(item.cantidad), 'carrito-cantidad'),
                        botonMini('+', () => cambiarCantidad(item.id, 1), !item.disponible),
                        botonMini('Quitar', () => {
                            comprador.carrito = comprador.carrito.filter((i) => i.id !== item.id);
                            dibujarCarrito();
                        }));
                if (!item.disponible) controles.append(texto('span', item.retirado ? 'Retirado' : 'Agotado', 'estado estado-agotado'));
                fila.append(arriba, controles);
                bloque.append(fila);
            });
            cont.append(bloque);
        });
        $('carrito-vacio').hidden = comprador.carrito.length > 0;
        $('carrito-total').textContent = precio(total);
        if (noValidos.length) mensajeCarrito('aviso', 'Quita estos productos antes de confirmar: ' + noValidos.join(', '), 'catalogo');
        else if ($('mensaje-carrito').dataset.origen === 'catalogo') ocultarMensajeCarrito();
        $('confirmar-compra').disabled = comprador.enviando || !comprador.carrito.length || noValidos.length > 0;
        $('confirmar-compra').textContent = comprador.enviando ? 'Enviando…' : 'Confirmar pedido';
    }

    async function confirmarCompra() {
        const nombre = $('nombre-estudiante').value.trim();
        if (!nombre) { mensajeCarrito('error', 'Escribe tu nombre.'); return $('nombre-estudiante').focus(); }
        comprador.enviando = true; dibujarCarrito();
        try {
            const resultado = await api('/api/compras', {
                method: 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ nombreEstudiante: nombre,
                    items: comprador.carrito.map((i) => ({ productoId: i.id, cantidad: i.cantidad })) })
            });
            guardarSeguimientos(resultado.pedidos);
            comprador.carrito = [];
            $('nombre-estudiante').value = '';
            dibujarCarrito();
            mostrarConfirmacion(resultado);
            await cargarSeguimientos();
        } catch (e) { mensajeCarrito('error', e.message); }
        finally { comprador.enviando = false; dibujarCarrito(); }
    }

    function mostrarConfirmacion(resultado) {
        const cont = $('compra-confirmada'); cont.replaceChildren(); cont.hidden = false;
        cont.append(texto('div', resultado.pedidos.length === 1
                ? 'Tu pedido entró a la cola.' : 'Cada pedido entró a la cola de su chaza.', 'mensaje exito'));
        resultado.pedidos.forEach((p) => {
            const b = document.createElement('div'); b.className = 'confirmacion-pedido';
            b.append(texto('div', 'Pedido #' + p.id + ' · ' + p.chazaNombre + ' · ' + p.estado, 'confirmacion-titulo'),
                    texto('div', 'El PIN aparecerá en “Mis pedidos” cuando esté listo.', 'nota'));
            cont.append(b);
        });
    }

    function guardarSeguimientos(pedidos) {
        const guardados = leerSeguimientos();
        pedidos.forEach((p) => guardados.unshift({ id: p.id, token: p.tokenSeguimiento, chaza: p.chazaNombre }));
        localStorage.setItem(CLAVE_SEGUIMIENTOS, JSON.stringify(guardados.slice(0, 50)));
    }

    function leerSeguimientos() {
        try { return JSON.parse(localStorage.getItem(CLAVE_SEGUIMIENTOS) || '[]'); }
        catch (e) { return []; }
    }

    async function cargarSeguimientos() {
        const guardados = leerSeguimientos();
        const cont = $('mis-pedidos'); cont.replaceChildren();
        $('sin-seguimientos').hidden = guardados.length > 0;
        for (const ref of guardados) {
            try {
                const p = await api('/api/pedidos/seguimiento/' + encodeURIComponent(ref.token));
                cont.append(tarjetaSeguimiento(p, ref.token));
            } catch (e) { if (e.status !== 404) throw e; }
        }
    }

    function tarjetaSeguimiento(p, token) {
        const card = document.createElement('article'); card.className = 'seguimiento-card';
        const cab = document.createElement('div'); cab.className = 'pedido-cab';
        cab.append(texto('strong', 'Pedido #' + p.id + ' · ' + p.chazaNombre),
                texto('span', p.estado, 'estado ' + (p.estadoCodigo === 'ENTREGADO' ? 'estado-ok' : 'estado-info')));
        card.append(cab);
        if (p.pin) card.append(texto('div', 'PIN para reclamar: ' + p.pin, 'pin-comprador'));
        const lista = document.createElement('ul'); lista.className = 'pedido-items';
        p.items.forEach((i) => lista.append(texto('li', i.cantidad + ' × ' + i.producto)));
        const olvidar = botonAccion('Olvidar', () => {
            const nuevos = leerSeguimientos().filter((r) => r.token !== token);
            localStorage.setItem(CLAVE_SEGUIMIENTOS, JSON.stringify(nuevos)); cargarSeguimientos();
        });
        olvidar.classList.add('boton-secundario-pequeno');
        card.append(lista, olvidar);
        return card;
    }

    function mensajeCarrito(tipo, mensaje, origen) {
        mostrarMensaje($('mensaje-carrito'), tipo, mensaje); $('mensaje-carrito').dataset.origen = origen || '';
    }
    function ocultarMensajeCarrito() { ocultarMensaje($('mensaje-carrito')); $('mensaje-carrito').dataset.origen = ''; }

    // ==================== VENDEDOR ====================
    const vendedor = { sesion: null, menu: null, editando: false, pinValidado: null, intervaloBloqueo: null };

    async function entrarVendedor() {
        restaurarBloqueoLocal();
        const sesion = await api('/api/auth/sesion');
        if (modo !== 'vendedor') return;
        if (sesion.autenticado) await mostrarPanelVendedor(sesion);
        else mostrarLogin();
    }

    // El servidor no tiene sesión de vendedor: se muestra el formulario y se olvida la marca de la pestaña.
    function mostrarLogin() {
        sessionStorage.removeItem(CLAVE_VENDEDOR_PESTANA);
        cancelarRefresco();
        limpiarVendedor();
    }

    async function mostrarPanelVendedor(sesion) {
        limpiarVendedor();
        vendedor.sesion = sesion;
        sessionStorage.setItem(CLAVE_VENDEDOR_PESTANA, '1');
        $('login-vendedor').hidden = true;
        $('panel-vendedor').hidden = false;
        $('nombre-chaza-vendedor').textContent = sesion.chazaNombre;
        $('usuario-vendedor').textContent = sesion.usuario;
        await refrescarVendedor();
        if (modo === 'vendedor' && vendedor.sesion === sesion) programarRefresco(refrescarVendedor);
    }

    async function iniciarSesion(evento) {
        evento.preventDefault();
        try {
            const sesion = await api('/api/auth/login', {
                method: 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ usuario: $('login-usuario').value.trim(), password: $('login-password').value })
            });
            sessionStorage.setItem(CLAVE_VENDEDOR_PESTANA, '1');
            sessionStorage.removeItem('chazapp-bloqueo-hasta');
            detenerContadorBloqueo();
            ocultarMensaje($('mensaje-login'));
            $('login-password').value = '';
            // Si la pestaña pasó a modo comprador mientras el servidor respondía, la sesión no se deja abierta.
            if (modo !== 'vendedor') { await salirDelModoVendedor(); return; }
            await mostrarPanelVendedor(sesion);
        } catch (e) {
            mostrarMensaje($('mensaje-login'), 'error', e.message);
            if (e.status === 423) iniciarBloqueo(Number(e.datos.segundosRestantes || 67));
        }
    }

    async function cerrarSesion() {
        if (await cerrarSesionServidor()) mostrarLogin();
        else mensajeVendedor('error', 'No se pudo cerrar la sesión. Intenta de nuevo.');
    }

    /** Cierra la sesión en el servidor. Devuelve false si no se pudo (la marca se conserva para reintentar). */
    async function cerrarSesionServidor() {
        try {
            await api('/api/auth/logout', { method: 'POST' });
            sessionStorage.removeItem(CLAVE_VENDEDOR_PESTANA);
            return true;
        } catch (e) { return false; }
    }

    /**
     * Al entrar al modo comprador: borra los datos del panel y, si el panel se abrió en esta pestaña,
     * cierra la sesión. Devuelve null si no había nada que cerrar, true si se cerró y false si falló.
     */
    async function salirDelModoVendedor() {
        limpiarVendedor();
        if (!sessionStorage.getItem(CLAVE_VENDEDOR_PESTANA)) return null;
        return cerrarSesionServidor();
    }

    // Deja la pantalla de vendedor como recién cargada: formulario de acceso visible y panel vacío.
    function limpiarVendedor() {
        vendedor.sesion = null; vendedor.menu = null; vendedor.pinValidado = null;
        cerrarEditores();
        ['cola-pendientes', 'cola-listos', 'inventario-vendedor', 'pedido-pin-validado']
                .forEach((id) => $(id).replaceChildren());
        $('pedido-pin-validado').hidden = true;
        $('pin-entrega').value = '';
        $('login-password').value = '';
        $('nombre-chaza-vendedor').textContent = '';
        $('usuario-vendedor').textContent = '';
        ocultarMensaje($('mensaje-vendedor'));
        $('login-vendedor').hidden = false;
        $('panel-vendedor').hidden = true;
    }

    function iniciarBloqueo(segundos) {
        const hasta = Date.now() + segundos * 1000;
        sessionStorage.setItem('chazapp-bloqueo-hasta', String(hasta));
        ejecutarContadorBloqueo(hasta);
    }

    function restaurarBloqueoLocal() {
        const hasta = Number(sessionStorage.getItem('chazapp-bloqueo-hasta') || 0);
        if (hasta > Date.now()) ejecutarContadorBloqueo(hasta);
    }

    function ejecutarContadorBloqueo(hasta) {
        detenerContadorBloqueo();
        const mostrados = new Set();
        const tick = () => {
            const restantes = Math.max(0, Math.ceil((hasta - Date.now()) / 1000));
            $('contador-bloqueo').hidden = false;
            $('contador-bloqueo').textContent = 'Acceso bloqueado: ' + restantes + ' s';
            $('boton-login').disabled = restantes > 0;
            if (restantes <= 33 && restantes > 0 && !mostrados.has('mitad')) {
                mostrados.add('mitad'); intentarMostrarImagenBloqueo();
            }
            if (restantes === 0) {
                if (!mostrados.has('final')) { mostrados.add('final'); intentarMostrarImagenBloqueo(); }
                detenerContadorBloqueo();
                sessionStorage.removeItem('chazapp-bloqueo-hasta');
                $('contador-bloqueo').hidden = true;
                $('boton-login').disabled = false;
            }
        };
        tick();
        vendedor.intervaloBloqueo = setInterval(tick, 250);
    }

    function detenerContadorBloqueo() {
        if (vendedor.intervaloBloqueo) clearInterval(vendedor.intervaloBloqueo);
        vendedor.intervaloBloqueo = null;
    }

    // Imágenes que pueden aparecer durante el bloqueo de acceso (están en static/img/).
    const PROBABILIDAD_IMAGEN_BLOQUEO = 99.0033;     // imagen normal: 67 %
    const PROBABILIDAD_IMAGEN_ESPECIAL = 0.0067;  // imagen especial: 0,67 %
    const RUTA_IMAGEN_BLOQUEO = '/img/login-bloqueo.svg';
    const RUTA_IMAGEN_ESPECIAL = '/img/login-bloqueo-especial.png';
    const DURACION_IMAGEN_BLOQUEO_MS = 1000;

    // Precarga para que no aparezcan vacías durante el segundo en que se muestran.
    [RUTA_IMAGEN_BLOQUEO, RUTA_IMAGEN_ESPECIAL].forEach((ruta) => { new Image().src = ruta; });

    function intentarMostrarImagenBloqueo() {
        let ruta;
        if (Math.random() < PROBABILIDAD_IMAGEN_ESPECIAL) {
            ruta = RUTA_IMAGEN_ESPECIAL;
        } else if (Math.random() < PROBABILIDAD_IMAGEN_BLOQUEO) {
            ruta = RUTA_IMAGEN_BLOQUEO;
        } else {
            return;
        }
        const overlay = $('imagen-bloqueo-overlay');
        overlay.querySelector('img').src = ruta;
        overlay.hidden = false;
        setTimeout(() => { overlay.hidden = true; }, DURACION_IMAGEN_BLOQUEO_MS);
    }

    async function refrescarVendedor() {
        // Una respuesta que llega después de salir del panel (o de cambiar de cuenta) se descarta.
        const sesion = vendedor.sesion;
        const vigente = () => sesion !== null && modo === 'vendedor' && vendedor.sesion === sesion;
        try {
            const cola = await api('/api/vendedor/cola');
            if (!vigente()) return;
            dibujarCola(cola);
            if (!vendedor.editando) {
                const menu = await api('/api/vendedor/menu');
                if (!vigente()) return;
                vendedor.menu = menu;
                dibujarMenuAdmin();
            }
            marcarEstado('Panel actualizado a las ' + new Date().toLocaleTimeString('es-CO'));
        } catch (e) {
            if (!vigente()) return;
            if (e.status === 401) mostrarLogin();
            else marcarEstado('No se pudo actualizar el panel.', true);
        }
    }

    function dibujarMenuAdmin() {
        const cont = $('inventario-vendedor'); cont.replaceChildren();
        if (!vendedor.menu) return;
        llenarSelectCategorias();
        vendedor.menu.categorias.forEach((cat) => {
            const bloque = document.createElement('section'); bloque.className = 'categoria-admin';
            const cab = document.createElement('div'); cab.className = 'categoria-admin-cab';
            cab.append(texto('strong', cat.nombre));
            const acc = document.createElement('div'); acc.className = 'acciones-inline';
            acc.append(botonMini('Editar', () => abrirCategoria(cat)),
                    botonMini('Eliminar', () => eliminarCategoria(cat.id)));
            cab.append(acc); bloque.append(cab);
            const lista = document.createElement('ul'); lista.className = 'lista-productos';
            cat.productos.forEach((p) => lista.append(filaProductoAdmin(p)));
            bloque.append(lista); cont.append(bloque);
        });
    }

    function filaProductoAdmin(p) {
        const fila = document.createElement('li'); fila.className = 'producto producto-admin' + (p.disponible ? '' : ' agotado');
        if (p.imagenUrl) fila.append(imagen(p.imagenUrl, p.nombre, 'producto-miniatura'));
        const info = document.createElement('div'); info.className = 'producto-info';
        info.append(texto('div', p.nombre, 'producto-nombre'), texto('div', p.descripcion || '', 'producto-descripcion'),
                texto('div', precio(p.precio), 'producto-precio'));
        const estado = texto('span', p.disponible ? 'Disponible' : 'Agotado',
                'estado ' + (p.disponible ? 'estado-ok' : 'estado-agotado'));
        const acciones = document.createElement('div'); acciones.className = 'acciones-producto';
        acciones.append(botonMini(p.disponible ? 'Agotar' : 'Reactivar', () => cambiarDisponibilidad(p)),
                botonMini('Editar', () => abrirProducto(p)), botonMini('Eliminar', () => eliminarProducto(p.id)));
        fila.append(info, estado, acciones);
        return fila;
    }

    function abrirCategoria(cat) {
        cerrarEditores(); vendedor.editando = true;
        $('categoria-id').value = cat ? cat.id : '';
        $('categoria-nombre').value = cat ? cat.nombre : '';
        $('form-categoria').hidden = false; $('categoria-nombre').focus();
    }

    function abrirProducto(p) {
        cerrarEditores(); vendedor.editando = true;
        llenarSelectCategorias();
        $('producto-id').value = p ? p.id : '';
        $('producto-nombre').value = p ? p.nombre : '';
        $('producto-descripcion').value = p ? (p.descripcion || '') : '';
        $('producto-precio').value = p ? p.precio : '';
        $('producto-categoria').value = p ? p.categoriaId : (vendedor.menu.categorias[0]?.id || '');
        $('producto-imagen').value = '';
        $('form-producto').hidden = false; $('producto-nombre').focus();
    }

    function cerrarEditores() {
        $('form-categoria').hidden = true; $('form-producto').hidden = true; vendedor.editando = false;
    }

    function llenarSelectCategorias() {
        const select = $('producto-categoria'); select.replaceChildren();
        (vendedor.menu?.categorias || []).forEach((c) => {
            const op = document.createElement('option'); op.value = c.id; op.textContent = c.nombre; select.append(op);
        });
    }

    async function guardarCategoria(evento) {
        evento.preventDefault();
        const id = $('categoria-id').value;
        try {
            await api('/api/vendedor/categorias' + (id ? '/' + id : ''), {
                method: id ? 'PUT' : 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ nombre: $('categoria-nombre').value.trim() })
            });
            cerrarEditores(); await refrescarVendedor();
        } catch (e) { mensajeVendedor('error', e.message); }
    }

    async function guardarProducto(evento) {
        evento.preventDefault();
        const id = $('producto-id').value;
        try {
            const producto = await api('/api/vendedor/productos' + (id ? '/' + id : ''), {
                method: id ? 'PUT' : 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ nombre: $('producto-nombre').value.trim(),
                    descripcion: $('producto-descripcion').value.trim(),
                    precio: Number($('producto-precio').value), categoriaId: Number($('producto-categoria').value) })
            });
            const archivo = $('producto-imagen').files[0];
            if (archivo) {
                const form = new FormData(); form.append('archivo', archivo);
                await api('/api/vendedor/productos/' + producto.id + '/imagen', { method: 'POST', body: form });
            }
            cerrarEditores(); await refrescarVendedor();
        } catch (e) { mensajeVendedor('error', e.message); }
    }

    async function cambiarDisponibilidad(p) {
        try {
            await api('/api/vendedor/productos/' + p.id + '/disponibilidad', {
                method: 'PUT', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ disponible: !p.disponible })
            });
            await refrescarVendedor();
        } catch (e) { mensajeVendedor('error', e.message); }
    }

    async function eliminarProducto(id) {
        if (!confirm('¿Retirar este producto del menú? Los pedidos anteriores se conservarán.')) return;
        try { await api('/api/vendedor/productos/' + id, { method: 'DELETE' }); await refrescarVendedor(); }
        catch (e) { mensajeVendedor('error', e.message); }
    }

    async function eliminarCategoria(id) {
        if (!confirm('¿Eliminar esta categoría vacía?')) return;
        try { await api('/api/vendedor/categorias/' + id, { method: 'DELETE' }); await refrescarVendedor(); }
        catch (e) { mensajeVendedor('error', e.message); }
    }

    function dibujarCola(cola) {
        const pendientes = $('cola-pendientes'); pendientes.replaceChildren();
        $('cola-vacia').hidden = cola.pendientes.length > 0;
        cola.pendientes.forEach((p, i) => pendientes.append(tarjetaPedido(p, i + 1)));
        const listos = $('cola-listos'); listos.replaceChildren();
        $('listos-vacio').hidden = cola.listos.length > 0;
        cola.listos.forEach((p) => listos.append(tarjetaPedido(p, null)));
    }

    function tarjetaPedido(p, turno) {
        const card = document.createElement('li'); card.className = 'pedido-cola';
        const cab = document.createElement('div'); cab.className = 'pedido-cab';
        cab.append(texto('span', (turno ? turno + '. ' : '') + p.nombreEstudiante + ' · #' + p.id, 'pedido-titulo'),
                texto('span', p.estado, 'estado estado-info'));
        card.append(cab, texto('div', 'Llegó: ' + new Date(p.fechaHora).toLocaleString('es-CO'), 'pedido-hora'));
        const items = document.createElement('ul'); items.className = 'pedido-items';
        p.items.forEach((i) => items.append(texto('li', i.cantidad + ' × ' + i.producto)));
        card.append(items, texto('div', 'Total: ' + precio(p.total), 'pedido-total'));
        if (p.puedeMarcarListo || p.puedeAvanzar) {
            const acciones = document.createElement('div'); acciones.className = 'acciones';
            acciones.append(botonAccion(p.puedeMarcarListo ? 'Marcar listo' : 'Pasar a ' + p.siguienteEstado,
                    () => avanzarPedido(p.id, p.puedeMarcarListo ? 'listo' : 'avanzar'), true));
            card.append(acciones);
        }
        return card;
    }

    async function avanzarPedido(id, accion) {
        try { await api('/api/vendedor/pedidos/' + id + '/' + accion, { method: 'POST' }); await refrescarVendedor(); }
        catch (e) { mensajeVendedor('error', e.message); }
    }

    async function validarPin(evento) {
        evento.preventDefault();
        const pin = $('pin-entrega').value;
        try {
            const p = await api('/api/vendedor/entregas/validar', {
                method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ pin })
            });
            vendedor.pinValidado = { pedidoId: p.pedidoId, pin };
            const cont = $('pedido-pin-validado'); cont.replaceChildren(); cont.hidden = false;
            cont.append(texto('strong', 'Pedido #' + p.pedidoId + ' · ' + p.nombreEstudiante));
            const lista = document.createElement('ul'); lista.className = 'pedido-items';
            p.items.forEach((i) => lista.append(texto('li', i.cantidad + ' × ' + i.producto)));
            cont.append(lista, texto('div', 'Total: ' + precio(p.total), 'pedido-total'),
                    botonAccion('Confirmar entrega', confirmarEntrega, true));
        } catch (e) { vendedor.pinValidado = null; $('pedido-pin-validado').hidden = true; mensajeVendedor('error', e.message); }
    }

    async function confirmarEntrega() {
        if (!vendedor.pinValidado) return;
        try {
            await api('/api/vendedor/pedidos/' + vendedor.pinValidado.pedidoId + '/entregar', {
                method: 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ pin: vendedor.pinValidado.pin })
            });
            vendedor.pinValidado = null; $('pedido-pin-validado').hidden = true; $('pin-entrega').value = '';
            mensajeVendedor('exito', 'Pedido entregado correctamente.'); await refrescarVendedor();
        } catch (e) { mensajeVendedor('error', e.message); }
    }

    function mensajeVendedor(tipo, mensaje) { mostrarMensaje($('mensaje-vendedor'), tipo, mensaje); }

    // ==================== UTILIDADES Y EVENTOS ====================
    function texto(tag, contenido, clase) {
        const el = document.createElement(tag); el.textContent = contenido;
        if (clase) el.className = clase; return el;
    }
    function imagen(src, alt, clase) { const img = document.createElement('img'); img.src = src; img.alt = alt; img.className = clase; return img; }
    function botonAccion(etiqueta, accion, primario) {
        const b = document.createElement('button'); b.type = 'button'; b.className = 'boton' + (primario ? ' boton-primario' : '');
        b.textContent = etiqueta; b.addEventListener('click', accion); return b;
    }
    function botonMini(etiqueta, accion, deshabilitado) {
        const b = botonAccion(etiqueta, accion); b.classList.add('mini'); b.disabled = Boolean(deshabilitado); return b;
    }
    function mostrarMensaje(el, tipo, mensaje) { el.className = 'mensaje ' + tipo; el.textContent = mensaje; el.hidden = false; }
    function ocultarMensaje(el) { el.hidden = true; el.textContent = ''; }

    async function cambiarModo(nuevo) {
        if (modo === nuevo) return;
        modo = nuevo; cancelarRefresco();
        $('pantalla-inicio').hidden = true; $('selector-modo').hidden = false;
        document.querySelectorAll('#selector-modo .modo').forEach((b) => b.classList.toggle('activo', b.dataset.modo === nuevo));
        // El comprador ve primero la pantalla de acceso; el catálogo aparece tras "Entrar".
        $('pantalla-comprador-auth').hidden = nuevo !== 'comprador';
        $('pantalla-comprador').hidden = true;
        $('pantalla-vendedor').hidden = nuevo !== 'vendedor';
        try {
            if (nuevo === 'comprador') { prepararAccesoComprador(); marcarEstado('Inicia sesión para ver los menús'); }
            else await entrarVendedor();
        }
        catch (e) { if (modo === nuevo) marcarEstado('No se pudo cargar: ' + e.message, true); }
    }

    // ==================== ACCESO DEL COMPRADOR ====================
    const accesoComprador = { correoVerificado: null };
    const DOMINIO_UNAL = /@unal\.edu\.co$/i;
    const esCorreoUnal = (correo) => DOMINIO_UNAL.test((correo || '').trim());

    async function prepararAccesoComprador() {
        mostrarPestanaAuth('login');
        $('contacto-chaza').hidden = true;
        $('pantalla-comprador-auth').hidden = false;
        $('pantalla-comprador').hidden = true;
        // Si ya había una sesión de comprador abierta, se entra directo al catálogo.
        try {
            const sesion = await api('/api/comprador/sesion');
            if (modo === 'comprador' && sesion && sesion.autenticado) await entrarAlCatalogoComprador();
        } catch (e) { /* sin sesión: se queda en la pantalla de acceso */ }
    }

    function mostrarPestanaAuth(cual) {
        const esLogin = cual === 'login';
        $('tab-login').classList.toggle('activa', esLogin);
        $('tab-registro').classList.toggle('activa', !esLogin);
        $('form-comprador-login').hidden = !esLogin;
        $('bloque-recuperacion').hidden = true;   // al cambiar de pestaña se sale de recuperación
        $('bloque-registro').hidden = esLogin;
        if (!esLogin) mostrarPasoRegistro('correo');
        ocultarMensaje($('mensaje-login-comprador'));
        ocultarMensaje($('mensaje-registro'));
    }

    function mostrarPasoRegistro(paso) {
        $('form-reg-correo').hidden = paso !== 'correo';
        $('form-reg-pin').hidden = paso !== 'pin';
        $('form-reg-perfil').hidden = paso !== 'perfil';
    }

    async function loginComprador(evento) {
        evento.preventDefault();
        ocultarMensaje($('mensaje-login-comprador'));
        if (!esCorreoUnal($('comprador-login-correo').value)) {
            return mostrarMensaje($('mensaje-login-comprador'), 'error',
                'Usa tu correo institucional @unal.edu.co.');
        }
        try {
            await api('/api/comprador/login', {
                method: 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    correo: $('comprador-login-correo').value.trim(),
                    password: $('comprador-login-password').value
                })
            });
            $('comprador-login-password').value = '';
            await entrarAlCatalogoComprador();
        } catch (e) { mostrarMensaje($('mensaje-login-comprador'), 'error', e.message); }
    }

    async function solicitarCodigoRegistro(evento) {
        if (evento) evento.preventDefault();
        ocultarMensaje($('mensaje-registro'));
        const correo = $('comprador-reg-correo').value.trim();
        if (!esCorreoUnal(correo)) {
            return mostrarMensaje($('mensaje-registro'), 'error',
                'Usa tu correo institucional @unal.edu.co.');
        }
        const boton = $('btn-enviar-codigo');
        boton.disabled = true;
        try {
            await api('/api/comprador/verificacion/solicitar', {
                method: 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ correo })
            });
            accesoComprador.correoVerificado = null;
            $('reg-correo-eco').textContent = correo;
            mostrarPasoRegistro('pin');
            $('comprador-reg-pin').value = '';
            $('comprador-reg-pin').focus();
            mostrarMensaje($('mensaje-registro'), 'exito', 'Te enviamos un código a tu correo.');
        } catch (e) { mostrarMensaje($('mensaje-registro'), 'error', e.message); }
        finally { boton.disabled = false; }
    }

    async function verificarCodigoRegistro(evento) {
        evento.preventDefault();
        ocultarMensaje($('mensaje-registro'));
        const correo = $('comprador-reg-correo').value.trim();
        try {
            await api('/api/comprador/verificacion/confirmar', {
                method: 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ correo, pin: $('comprador-reg-pin').value.trim() })
            });
            accesoComprador.correoVerificado = correo;
            mostrarPasoRegistro('perfil');
            $('comprador-reg-nombre').focus();
            mostrarMensaje($('mensaje-registro'), 'exito', 'Correo verificado. Completa tu perfil.');
        } catch (e) { mostrarMensaje($('mensaje-registro'), 'error', e.message); }
    }

    async function crearCuentaComprador(evento) {
        evento.preventDefault();
        ocultarMensaje($('mensaje-registro'));
        try {
            await api('/api/comprador/registro', {
                method: 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    correo: ($('comprador-reg-correo').value || accesoComprador.correoVerificado || '').trim(),
                    password: $('comprador-reg-password').value,
                    nombre: $('comprador-reg-nombre').value.trim(),
                    telefono: $('comprador-reg-telefono').value.trim(),
                    carrera: $('comprador-reg-carrera').value.trim()
                })
            });
            $('comprador-reg-password').value = '';
            await entrarAlCatalogoComprador();
        } catch (e) { mostrarMensaje($('mensaje-registro'), 'error', e.message); }
    }

    async function entrarAlCatalogoComprador() {
        if (modo !== 'comprador') return;
        $('pantalla-comprador-auth').hidden = true;
        $('pantalla-comprador').hidden = false;
        try {
            const sesion = await api('/api/comprador/sesion');
            $('comprador-sesion-nombre').textContent = (sesion && sesion.autenticado)
                ? ('Hola, ' + (sesion.nombreCompleto || sesion.email)) : '';
        } catch (e) { /* si falla la consulta de sesión, se continúa igual */ }
        try { await entrarComprador(); }
        catch (e) { if (modo === 'comprador') marcarEstado('No se pudo cargar: ' + e.message, true); }
    }

    // ---------- Recuperación de contraseña ----------
    function mostrarVistaAcceso(cual) {
        // cual: 'login' | 'recuperacion'
        $('form-comprador-login').hidden = cual !== 'login';
        $('bloque-recuperacion').hidden = cual !== 'recuperacion';
        ocultarMensaje($('mensaje-login-comprador'));
        ocultarMensaje($('mensaje-recuperacion'));
        if (cual === 'recuperacion') mostrarPasoRecuperacion('correo');
    }

    function mostrarPasoRecuperacion(paso) {
        $('form-rec-correo').hidden = paso !== 'correo';
        $('form-rec-pin').hidden = paso !== 'pin';
        $('form-rec-password').hidden = paso !== 'password';
    }

    async function solicitarCodigoRecuperacion(evento) {
        if (evento) evento.preventDefault();
        ocultarMensaje($('mensaje-recuperacion'));
        const correo = $('comprador-rec-correo').value.trim();
        if (!esCorreoUnal(correo)) {
            return mostrarMensaje($('mensaje-recuperacion'), 'error',
                'Usa tu correo institucional @unal.edu.co.');
        }
        const boton = $('btn-rec-enviar-codigo');
        boton.disabled = true;
        try {
            await api('/api/comprador/recuperacion/solicitar', {
                method: 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ correo })
            });
            $('rec-correo-eco').textContent = correo;
            mostrarPasoRecuperacion('pin');
            $('comprador-rec-pin').value = '';
            $('comprador-rec-pin').focus();
            mostrarMensaje($('mensaje-recuperacion'), 'exito', 'Te enviamos un código a tu correo.');
        } catch (e) { mostrarMensaje($('mensaje-recuperacion'), 'error', e.message); }
        finally { boton.disabled = false; }
    }

    async function verificarCodigoRecuperacion(evento) {
        evento.preventDefault();
        ocultarMensaje($('mensaje-recuperacion'));
        const correo = $('comprador-rec-correo').value.trim();
        try {
            await api('/api/comprador/recuperacion/confirmar', {
                method: 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ correo, pin: $('comprador-rec-pin').value.trim() })
            });
            mostrarPasoRecuperacion('password');
            $('comprador-rec-password').value = '';
            $('comprador-rec-password').focus();
            mostrarMensaje($('mensaje-recuperacion'), 'exito', 'Código verificado. Crea tu nueva contraseña.');
        } catch (e) { mostrarMensaje($('mensaje-recuperacion'), 'error', e.message); }
    }

    async function restablecerPasswordComprador(evento) {
        evento.preventDefault();
        ocultarMensaje($('mensaje-recuperacion'));
        try {
            await api('/api/comprador/recuperacion/restablecer', {
                method: 'POST', headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    correo: $('comprador-rec-correo').value.trim(),
                    password: $('comprador-rec-password').value
                })
            });
            $('comprador-rec-password').value = '';
            mostrarVistaAcceso('login');
            mostrarMensaje($('mensaje-login-comprador'), 'exito',
                'Contraseña actualizada. Inicia sesión con tu nueva contraseña.');
        } catch (e) { mostrarMensaje($('mensaje-recuperacion'), 'error', e.message); }
    }

    async function cerrarSesionComprador() {
        try { await api('/api/comprador/logout', { method: 'POST' }); }
        catch (e) { /* aunque falle el logout en el servidor, se vuelve a la pantalla de acceso */ }
        cancelarRefresco();
        comprador.carrito = [];
        comprador.chazaSeleccionadaId = null;
        $('comprador-sesion-nombre').textContent = '';
        $('pantalla-comprador').hidden = true;
        prepararAccesoComprador();
        marcarEstado('Sesión cerrada');
    }

    document.querySelectorAll('[data-modo]').forEach((el) => el.addEventListener('click', () => cambiarModo(el.dataset.modo)));
    // Acceso del comprador: pestañas, login, registro por pasos y panel de contacto de chaza.
    document.querySelectorAll('[data-auth-tab]').forEach((b) =>
        b.addEventListener('click', () => mostrarPestanaAuth(b.dataset.authTab)));
    $('form-comprador-login').addEventListener('submit', loginComprador);
    $('form-reg-correo').addEventListener('submit', solicitarCodigoRegistro);
    $('form-reg-pin').addEventListener('submit', verificarCodigoRegistro);
    $('form-reg-perfil').addEventListener('submit', crearCuentaComprador);
    $('btn-reenviar-codigo').addEventListener('click', () => solicitarCodigoRegistro());
    $('btn-cambiar-correo').addEventListener('click', () => mostrarPasoRegistro('correo'));
    // Recuperación de contraseña
    $('ir-recuperacion').addEventListener('click', () => mostrarVistaAcceso('recuperacion'));
    $('rec-volver-login').addEventListener('click', () => mostrarVistaAcceso('login'));
    $('form-rec-correo').addEventListener('submit', solicitarCodigoRecuperacion);
    $('form-rec-pin').addEventListener('submit', verificarCodigoRecuperacion);
    $('form-rec-password').addEventListener('submit', restablecerPasswordComprador);
    $('btn-rec-reenviar').addEventListener('click', () => solicitarCodigoRecuperacion());
    $('ver-contacto-chaza').addEventListener('click', () => { $('contacto-chaza').hidden = false; });
    $('ocultar-contacto-chaza').addEventListener('click', () => { $('contacto-chaza').hidden = true; });
    $('cerrar-sesion-comprador').addEventListener('click', cerrarSesionComprador);
    // Modal "Agregar chaza": accesible desde cualquier pantalla mediante el botón flotante.
    const abrirModalChaza = () => { $('modal-agregar-chaza').hidden = false; };
    const cerrarModalChaza = () => { $('modal-agregar-chaza').hidden = true; };
    $('fab-agregar-chaza').addEventListener('click', abrirModalChaza);
    $('cerrar-modal-chaza').addEventListener('click', cerrarModalChaza);
    $('modal-agregar-chaza').addEventListener('click', (e) => { if (e.target.id === 'modal-agregar-chaza') cerrarModalChaza(); });
    document.addEventListener('keydown', (e) => { if (e.key === 'Escape') cerrarModalChaza(); });
    $('confirmar-compra').addEventListener('click', confirmarCompra);
    $('volver-catalogo').addEventListener('click', () => {
    comprador.chazaSeleccionadaId = null;
    dibujarVistaComprador();});
    $('form-login').addEventListener('submit', iniciarSesion);
    $('cerrar-sesion').addEventListener('click', cerrarSesion);
    $('agregar-categoria').addEventListener('click', () => abrirCategoria(null));
    $('agregar-producto').addEventListener('click', () => abrirProducto(null));
    $('form-categoria').addEventListener('submit', guardarCategoria);
    $('form-producto').addEventListener('submit', guardarProducto);
    document.querySelectorAll('.cancelar-editor').forEach((b) => b.addEventListener('click', cerrarEditores));
    $('form-pin').addEventListener('submit', validarPin);
})();
