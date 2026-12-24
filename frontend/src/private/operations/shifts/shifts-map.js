// js/private/operations/shifts/shift-map.js
import loadGoogleMapsAPI from '../../../shared/maps/googlemaps-loader.js';
import { initMap } from '../../../shared/maps/init-map.js';

const COLOR = { site: '#5F6368', in: '#137333', out: '#1A56C4' };
const SAME_SPOT_M = 3;   // más cerca que esto, los dos marcadores se taparían

function pin(text, color) {
    const box = document.createElement('div');
    box.textContent = text;
    box.style.cssText =
        `background:${color};color:#fff;font:600 13px/1 sans-serif;padding:7px 10px;` +
        'border-radius:999px;border:2px solid #fff;box-shadow:0 1px 5px rgba(0,0,0,.5);' +
        'position:relative;margin-bottom:8px';
    const tip = document.createElement('span');        // la punta señala la posición exacta
    tip.style.cssText =
        'position:absolute;left:50%;top:100%;transform:translateX(-50%);' +
        'border:7px solid transparent;border-top-color:#fff;border-bottom:0';
    box.appendChild(tip);
    return box;
}

const hasPosition = (m) => m?.lat != null && m?.lon != null;
const toLatLng = (m) => ({ lat: Number(m.lat), lng: Number(m.lon) });

function meters(a, b) {
    const rad = Math.PI / 180;
    const x = (b.lng - a.lng) * rad * Math.cos(((a.lat + b.lat) / 2) * rad);
    const y = (b.lat - a.lat) * rad;
    return Math.hypot(x, y) * 6371000;
}

/** Dibuja el sitio con su radio permitido y dónde se marcó la entrada y la salida. */
export async function createShiftMap(containerId, apiKey, { site, radius, checkIn, checkOut }) {
    await loadGoogleMapsAPI(apiKey);
    const map = await initMap(containerId, { mapTypeId: 'hybrid', zoom: 18 });
    const { AdvancedMarkerElement } = await google.maps.importLibrary('marker');

    const layers = [];
    const bounds = new google.maps.LatLngBounds();
    const add = (position, text, color, title, zIndex) => {
        layers.push(new AdvancedMarkerElement({ map, position, content: pin(text, color), title, zIndex }));
        bounds.extend(position);
    };

    if (hasPosition(site)) {
        const center = toLatLng(site);
        const circle = new google.maps.Circle({
            map, center, radius,
            strokeColor: '#fff', strokeWeight: 2, fillColor: '#34A853', fillOpacity: 0.2,
        });
        layers.push(circle);
        bounds.union(circle.getBounds());
        add(center, 'Sitio', COLOR.site, 'Ubicación del sitio', 1);
    }

    const entry = hasPosition(checkIn) ? toLatLng(checkIn) : null;
    const exit = hasPosition(checkOut) ? toLatLng(checkOut) : null;
    if (entry && exit && meters(entry, exit) < SAME_SPOT_M) {
        add(entry, 'Entrada y salida', COLOR.in, 'Marcó entrada y salida aquí', 3);
    } else {
        if (entry) add(entry, 'Entrada', COLOR.in, 'Marcó entrada aquí', 3);
        if (exit) add(exit, 'Salida', COLOR.out, 'Marcó salida aquí', 2);
    }

    if (!bounds.isEmpty()) map.fitBounds(bounds, 40);

    return {
        destroy() {
            layers.forEach((l) => (l.setMap ? l.setMap(null) : (l.map = null)));
            layers.length = 0;
        },
    };
}
