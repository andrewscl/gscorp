import{f as k}from"../../auth.js";import{n as v}from"../../navigation-handler.js";import{a as b,w as E,b as $,h as C,m as L}from"../../chunks/checkpoints-store-D1FT4lEP.js";const I=()=>document.getElementById("target-patrol-externalId").value;let i=[],l=[],u=null;const g=t=>document.querySelector(t),M=(()=>{let t=!1,e=null;return n=>(t||(e=new Promise((o,r)=>{const a=document.createElement("script");a.src=`https://maps.googleapis.com/maps/api/js?key=${n}&v=weekly`,a.async=!0,a.defer=!0,a.onload=()=>{console.log("[Google Maps API] Script cargado correctamente."),t=!0,o()},a.onerror=s=>{console.error("[Google Maps API] Error al cargar el script:",s),r(new Error("Error al cargar Google Maps API"))},document.head.appendChild(a)})),e)})(),P=async()=>{const t=document.getElementById("patrols-map-picker");if(!t){console.warn("[initMap] Contenedor #patrols-map-picker no encontrado en el DOM.");return}try{const{Map:e}=await google.maps.importLibrary("maps"),n=new e(t,{center:{lat:-33.4489,lng:-70.6693},zoom:12,mapId:googleMapsConfig.mapId,disableDefaultUI:!0,mapTypeId:"hybrid"});console.log("[initMap] Mapa inicializado."),window.mapInstance=n,await S(),await x(),n.addListener("click",o=>{B(o.latLng)})}catch(e){console.error("[initMap] Error al inicializar el mapa:",e)}};async function S(){const t=document.getElementById("target-site-id"),e=t?t.value:null;if(!e){console.error("No se pudo obtener el ID del sitio del input oculto");return}try{const n=await k("/api/sites/projections-by-user",{method:"GET",headers:{Accept:"application/json"}});if(!n.ok){console.log("Error al cargar sitios. Intente nuevamente.");return}const o=await n.json();if(!Array.isArray(o)||!o.every(a=>a.id&&a.lat&&a.lon)){console.log("Datos de sitios inválidos.");return}console.log("Buscando siteId:",e),console.log("IDs disponibles en siteData:",o.map(a=>a.id));const r=o.find(a=>Number(a.id)===Number(e));console.log("site: "+r),T(r)}catch(n){console.error("Fallo al obtener sitios:",n),console.log("Error al cargar sitios. Intente nuevamente.")}}async function T(t){const{AdvancedMarkerElement:e,PinElement:n}=await google.maps.importLibrary("marker"),o=new google.maps.LatLngBounds,r=document.createElement("div");r.style.backgroundColor="#fff",r.style.border="1px solid grey",r.style.padding="4px 8px",r.style.borderRadius="8px",r.style.boxShadow="0 2px 6px rgba(0,0,0,0.3)",r.style.position="absolute",r.style.top="-40px",r.style.left="50%",r.style.transform="translateX(-50%)",r.style.whiteSpace="nowrap",r.style.display="none",r.textContent=`Sitio: ${t.name||"Sin Nombre"}`;const a=new n({scale:.8,glyphColor:"#3176e3",background:"#359dd1",borderColor:"#1d4d9b"}),s=document.createElement("div");s.style.position="relative",s.appendChild(a.element),s.appendChild(r),new e({map:window.mapInstance,position:{lat:t.lat,lng:t.lon},content:s}),s.addEventListener("mouseenter",()=>{r.style.display="block"}),s.addEventListener("mouseleave",()=>{r.style.display="none"}),o.extend(new google.maps.LatLng(t.lat,t.lon)),console.log(`[addSitesToMapAndSelect] Marcador añadido para sitio: ${t.id}`),window.mapInstance.fitBounds(o)}async function w(t,e){const{InfoWindow:n}=await google.maps.importLibrary("maps"),o=i[e];if(!o){console.error("No se encontró el punto para el índice:",e);return}const r=e===0?"display:none;":"display:block;";window.currentInfoWindow&&(typeof d=="function"&&d(),window.currentInfoWindow.close()),window.currentInfoWindow=new n({content:`
        <div class="custom-infowindow" data-current-index="${e}">

            <div class="iw-header">
                <strong>Configuración Punto ${e+1}</strong>
            </div>

            <div class="iw-body">
                <div class="iw-field">
                    <label>Nombre del punto</label>
                    <input type="text" id="infowindow-name-${e}" 
                        value="${o.name||""}" 
                        placeholder="Ej. Acceso Principal">
                </div>

                <div class="iw-field">
                    <label>Descripción</label>
                    <textarea id="infowindow-description-${e}" 
                            placeholder="Ej. Revisar candados">${o.description||""}</textarea>
                </div>

                <div class="iw-row">
                    <div class="iw-field">
                        <label>Permanencia (min)</label>
                        <input type="number" id="infowindow-stay-${e}" min="0"
                            value="${o.stayTime||5}">
                    </div>
                    <div class="iw-field" style="${r}">
                        <label>Tránsito (min)</label>
                        <input type="number" id="infowindow-transit-${e}" min="0"
                            value="${o.transitTime||3}">
                    </div>
                </div>
            </div>

            <div class="iw-actions">
                <button class="btn-drag" onclick="toggleDraggable(${e})">
                    Mover
                </button>
                <button class="btn-remove" onclick="removeCheckpoint(${e})">
                    Eliminar
                </button>
            </div>

        </div>`}),window.currentInfoWindow.addListener("domready",()=>{const a=document.querySelector(`.custom-infowindow[data-current-index="${e}"]`);a&&a.addEventListener("input",s=>{const p=document.getElementById(`infowindow-name-${e}`),c=document.getElementById(`infowindow-description-${e}`),y=document.getElementById(`infowindow-stay-${e}`),h=document.getElementById(`infowindow-transit-${e}`);p&&(i[e].name=p.value),c&&(i[e].description=c.value),y&&(i[e].stayTime=parseInt(y.value)||0),h&&(i[e].transitTime=parseInt(h.value)||0),l&&l[e]&&(p&&(l[e].title=p.value),c&&(l[e].description=c.value))})}),window.currentInfoWindow.addListener("closeclick",()=>{typeof d=="function"&&d()}),window.currentInfoWindow.open(window.mapInstance,t)}async function B(t){const{AdvancedMarkerElement:e,PinElement:n}=await google.maps.importLibrary("marker"),o=i.length+1,r=new n({glyph:o.toString(),background:"#FBBC04",borderColor:"#137333",glyphColor:"white"}),a=new e({map:window.mapInstance,position:t,content:r.element,title:`Punto de control ${o}`});a.addListener("click",()=>{const s=l.indexOf(a);console.log("Marcador clickeado. Índice encontrado:",s),console.log("Total marcadores en array:",l.length),s!==-1?w(a,s):console.error("Error: El marcador clickeado no existe en checkpointMarkers.")}),i.push({latitude:t.lat(),longitude:t.lng(),checkpointOrder:o,name:`Punto ${o}`,stayTime:5,transitTime:o===1?0:3}),l.push(a),m(),f(),console.log("Checkpoints actuales:",i)}function m(){const t=document.getElementById("checkpoint-list-body");t.innerHTML="",i.forEach((e,n)=>{const o=n===0?'<span class="text-muted">---</span>':`${e.transitTime||0} min`,r=`
            <tr>
                <td class="text-center">
                    <span class="badge bg-primary">${n+1}</span>
                </td>
                <td>
                    <div class="fw-bold text-truncate" style="max-width: 150px;" title="${e.name||"Sin nombre"}">
                        ${e.name||'<i class="text-muted">Punto sin nombre</i>'}
                    </div>
                </td>
                <td class="small text-muted">
                    ${e.latitude.toFixed(5)}, ${e.longitude.toFixed(5)}
                </td>
                <td class="text-center">
                    ${e.stayTime||0} min
                </td>
                <td class="text-center">
                    ${o}
                </td>
                <td class="text-end">
                    <button class="btn btn-sm btn-outline-danger border-0" 
                            onclick="removeCheckpoint(${n})" 
                            title="Eliminar punto">
                        <i class="bi bi-trash"></i> Eliminar
                    </button>
                </td>
            </tr>`;t.insertAdjacentHTML("beforeend",r)})}window.removeCheckpoint=function(t){l[t]&&l[t].setMap(null),i.splice(t,1),l.splice(t,1),i.forEach((e,n)=>e.order=n+1),A(),f(),m()};function A(){l.forEach((t,e)=>{const n=e+1,o=new google.maps.marker.PinElement({glyphText:n.toString(),background:"#FBBC04"});t.content=o.element,t.title=`Punto ${n}`,google.maps.event.clearInstanceListeners(t),t.addListener("click",()=>{w(t,e)})})}function f(){const t=i.map(e=>({lat:e.latitude,lng:e.longitude}));u?u.setPath(t):u=new google.maps.Polyline({path:t,geodesic:!0,strokeColor:"#FF0000",strokeOpacity:1,strokeWeight:3,map:window.mapInstance})}function D(){l.forEach(t=>t.setMap(null)),l=[],i=[],u&&u.setPath([]),m(),console.log("Ruta reseteada correctamente.")}function d(){const t=document.querySelector(".custom-infowindow");if(t){const e=parseInt(t.getAttribute("data-current-index"),10);if(!Number.isNaN(e)&&i[e]){const n=document.getElementById(`infowindow-name-${e}`),o=document.getElementById(`infowindow-description-${e}`),r=t.querySelectorAll('input[type="number"]');n&&(i[e].name=n.value),o&&(i[e].description=o.value),r.length>=2&&(i[e].stayTime=b(r[0].value,5),i[e].transitTime=b(r[1].value,3))}}E(I(),$(i))}async function N(){const t=g("#target-patrol-externalId").value;if(!C(i)){alert("Define al menos un punto activo en la ruta antes de confirmar.");return}if(i.some(o=>o.active!==!1&&!String(o.name??"").trim())){alert("Todos los puntos activos necesitan un nombre.");return}d();const e=I();L(e);const n=g("#btn-confirm-map");n&&(n.disabled=!0);try{await v(`/private/patrols/edit/${t}`)}finally{n&&(n.disabled=!1)}}const x=async()=>{let t=null;const e=localStorage.getItem("pending_checkpoints");if(e)try{t=JSON.parse(e),console.log("[MapPicker] Cargando puntos editados desde LocalStorage:",t)}catch(n){console.error("Error al parsear pending_checkpoints de LocalStorage:",n)}if(!t){const n=document.getElementById("checkpoints-data");if(!n||!n.value){console.warn("No se encontraron puntos pre-cargados en el DOM ni en LocalStorage.");return}try{t=JSON.parse(n.value),console.log("[MapPicker] LocalStorage vacío. Cargando puntos por defecto del servidor.")}catch(o){console.error("Error al parsear los puntos del input oculto:",o);return}}if(!(!t||t.length===0))try{const{AdvancedMarkerElement:n,PinElement:o}=await google.maps.importLibrary("marker"),r=new google.maps.LatLngBounds;i=[],l=[];for(const a of t){const s={lat:parseFloat(a.latitude),lng:parseFloat(a.longitude)};r.extend(s);const p=new o({glyph:a.checkpointOrder.toString(),background:"#FBBC04",borderColor:"#137333",glyphColor:"white"}),c=new n({map:window.mapInstance,position:s,content:p.element,title:a.name,gmpDraggable:!1});c.description=a.description||"",i.push({externalId:a.externalId,latitude:s.lat,longitude:s.lng,checkpointOrder:a.checkpointOrder,name:a.name,description:a.description,stayTime:a.stayTime,transitTime:a.minutesToReach}),l.push(c),c.addListener("click",()=>{w(c,a.checkpointOrder-1)})}f(),m(),window.mapInstance.fitBounds(r)}catch(n){console.error("Error al parsear los puntos ocultos:",n)}};async function F(){const t=document.getElementById("target-patrol-externalId").value;console.log(`[MapPicker] Navegando a patrol: ${t}`);const e=`/private/patrols/edit/${t}`;console.log(`[MapPicker] Cancelando edición en el mapa. Navegando a ${e}`),await v(e)}function W(){document.getElementById("btn-clear-path")?.addEventListener("click",()=>{confirm("¿Borrar todos los puntos?")&&D()}),g("#btn-confirm-map").addEventListener("click",N),g("#btn-cancel-path").addEventListener("click",F)}window.toggleDraggable=t=>{typeof d=="function"&&d();const e=l[t];e&&(e.gmpDraggable=!0,e.content&&(e.content.style.cursor="move",e.content.style.opacity="0.8"),window.infoWindowInstance&&window.infoWindowInstance.close(),e.addListener("dragend",n=>{const o=e.position,r=typeof o.lat=="function"?o.lat():o.lat,a=typeof o.lng=="function"?o.lng():o.lng;i[t].latitude=r,i[t].longitude=a,typeof d=="function"&&d(),e.content&&(e.content.style.opacity="1"),f(),m(),console.log(`Punto ${t} movido a: ${r}, ${a}`)}),alert("Ahora puedes arrastrar el marcador amarillo en el mapa."))};(async function(){console.log("[init] IIFE iniciado");const e=googleMapsConfig.apiKey;try{await M(e),P(),W()}catch(n){console.error("[site-map.js] Error al cargar la API de Google Maps:",n)}})();
