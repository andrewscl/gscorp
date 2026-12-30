import loadGoogleMapsAPI from '../../../../shared/maps/googlemaps-loader';
import { initMap } from '../../../../shared/maps/init-map';

const COLOR = {
    marked:  { bg: '#34A853', border: '#137333' },   // ya marcado
    next:    { bg: '#FBBC04', border: '#B06000' },   // el que sigue
    pending: { bg: '#9AA0A6', border: '#5F6368' },   // por delante
};

export async function createPatrolMap(containerId, apiKey, { readOnly = false} = {} ) {
    await loadGoogleMapsAPI(apiKey);
    const map = await initMap(containerId, { mapTypeId: 'hybrid', zoom: 17 });
    const { AdvancedMarkerElement, PinElement } = await google.maps.importLibrary('marker');

    let markers = [];
    let line = null;
    let me = null;
    let fitted = false;

    function setCheckpoints(points) {
        markers.forEach(m => { m.map = null; });
        markers = [];

        const ordered = [...points].sort((a, b) => a.order - b.order);
        const nextId = readOnly
            ? undefined
            : ordered.find(p => !p.arrivalTime)?.checkpointExternalId
        const path = [];
        const bounds = new google.maps.LatLngBounds();

        for (const p of ordered) {
            const position = { lat: Number(p.latitude), lng: Number(p.longitude) };
            const kind = p.arrivalTime ? 'marked'
                    : (!readOnly && p.checkpointExternalId === nextId) ? 'next'
                    : 'pending';
            const pin = new PinElement({
                glyph: String(p.order),
                background: COLOR[kind].bg,
                borderColor: COLOR[kind].border,
                glyphColor: 'white',
                scale: kind === 'next' ? 1.3 : 1,
            });
            markers.push(new AdvancedMarkerElement({
                map, position, content: pin.element, title: p.name,
            }));
            path.push(position);
            bounds.extend(position);
        }

        if (line) line.setPath(path);
        else line = new google.maps.Polyline({
            path, geodesic: true, strokeColor: '#FF0000', strokeOpacity: 1, strokeWeight: 3, map,
        });

        if (!fitted && path.length) { map.fitBounds(bounds); fitted = true; }
    }

    function setMyPosition(lat, lng) {
        const position = { lat, lng };
        if (!me) {
            const dot = document.createElement('div');
            dot.style.cssText =
                'width:16px;height:16px;border-radius:50%;background:#1a73e8;border:3px solid #fff;box-shadow:0 0 4px rgba(0,0,0,.5)';
            me = new AdvancedMarkerElement({ map, position, content: dot, title: 'Tu posición' });
        } else {
            me.position = position;
        }
    }

    function destroy() {
        markers.forEach(m => { m.map = null; });
        if (line) line.setMap(null);
        if (me) me.map = null;
        markers = []; line = null; me = null;
    }

    return { map, setCheckpoints, setMyPosition, destroy };
}