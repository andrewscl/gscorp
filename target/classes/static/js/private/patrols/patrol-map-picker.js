import{f as k}from"../../auth.js";import{n as b}from"../../navigation-handler.js";const g=(t,e)=>{const n=parseInt(t,10);return Number.isNaN(n)?e:n},E=t=>`pending_checkpoints:${t}`,$=t=>`checkpoints_returning:${t}`,C=(t,e)=>localStorage.setItem(E(t),JSON.stringify(e)),L=t=>sessionStorage.setItem($(t),"1");function M(t){const e=o=>({externalId:o.externalId||null,name:String(o.name??"").trim(),description:o.description||"",latitude:o.latitude,longitude:o.longitude,stayTime:g(o.stayTime,5),transitTime:g(o.transitTime,3),active:o.active!==!1}),n=t.map(e);return[...n.filter(o=>o.active),...n.filter(o=>!o.active)].map((o,i)=>({...o,checkpointOrder:i+1}))}const S=t=>t.some(e=>e.active!==!1),I=()=>document.getElementById("target-patrol-externalId").value;let r=[],l=[],u=null;const f=t=>document.querySelector(t),P=(()=>{let t=!1,e=null;return n=>(t||(e=new Promise((a,o)=>{const i=document.createElement("script");i.src=`https://maps.googleapis.com/maps/api/js?key=${n}&v=weekly`,i.async=!0,i.defer=!0,i.onload=()=>{console.log("[Google Maps API] Script cargado correctamente."),t=!0,a()},i.onerror=s=>{console.error("[Google Maps API] Error al cargar el script:",s),o(new Error("Error al cargar Google Maps API"))},document.head.appendChild(i)})),e)})(),T=async()=>{const t=document.getElementById("patrols-map-picker");if(!t){console.warn("[initMap] Contenedor #patrols-map-picker no encontrado en el DOM.");return}try{const{Map:e}=await google.maps.importLibrary("maps"),n=new e(t,{center:{lat:-33.4489,lng:-70.6693},zoom:12,mapId:googleMapsConfig.mapId,disableDefaultUI:!0,mapTypeId:"hybrid"});console.log("[initMap] Mapa inicializado."),window.mapInstance=n,await B(),await F(),n.addListener("click",a=>{N(a.latLng)})}catch(e){console.error("[initMap] Error al inicializar el mapa:",e)}};async function B(){const t=document.getElementById("target-site-id"),e=t?t.value:null;if(!e){console.error("No se pudo obtener el ID del sitio del input oculto");return}try{const n=await k("/api/sites/projections-by-user",{method:"GET",headers:{Accept:"application/json"}});if(!n.ok){console.log("Error al cargar sitios. Intente nuevamente.");return}const a=await n.json();if(!Array.isArray(a)||!a.every(i=>i.id&&i.lat&&i.lon)){console.log("Datos de sitios inválidos.");return}console.log("Buscando siteId:",e),console.log("IDs disponibles en siteData:",a.map(i=>i.id));const o=a.find(i=>Number(i.id)===Number(e));console.log("site: "+o),A(o)}catch(n){console.error("Fallo al obtener sitios:",n),console.log("Error al cargar sitios. Intente nuevamente.")}}async function A(t){const{AdvancedMarkerElement:e,PinElement:n}=await google.maps.importLibrary("marker"),a=new google.maps.LatLngBounds,o=document.createElement("div");o.style.backgroundColor="#fff",o.style.border="1px solid grey",o.style.padding="4px 8px",o.style.borderRadius="8px",o.style.boxShadow="0 2px 6px rgba(0,0,0,0.3)",o.style.position="absolute",o.style.top="-40px",o.style.left="50%",o.style.transform="translateX(-50%)",o.style.whiteSpace="nowrap",o.style.display="none",o.textContent=`Sitio: ${t.name||"Sin Nombre"}`;const i=new n({scale:.8,glyphColor:"#3176e3",background:"#359dd1",borderColor:"#1d4d9b"}),s=document.createElement("div");s.style.position="relative",s.appendChild(i.element),s.appendChild(o),new e({map:window.mapInstance,position:{lat:t.lat,lng:t.lon},content:s}),s.addEventListener("mouseenter",()=>{o.style.display="block"}),s.addEventListener("mouseleave",()=>{o.style.display="none"}),a.extend(new google.maps.LatLng(t.lat,t.lon)),console.log(`[addSitesToMapAndSelect] Marcador añadido para sitio: ${t.id}`),window.mapInstance.fitBounds(a)}async function y(t,e){const{InfoWindow:n}=await google.maps.importLibrary("maps"),a=r[e];if(!a){console.error("No se encontró el punto para el índice:",e);return}const o=e===0?"display:none;":"display:block;";window.currentInfoWindow&&(typeof d=="function"&&d(),window.currentInfoWindow.close()),window.currentInfoWindow=new n({content:`
        <div class="custom-infowindow" data-current-index="${e}">

            <div class="iw-header">
                <strong>Configuración Punto ${e+1}</strong>
            </div>

            <div class="iw-body">
                <div class="iw-field">
                    <label>Nombre del punto</label>
                    <input type="text" id="infowindow-name-${e}" 
                        value="${a.name||""}" 
                        placeholder="Ej. Acceso Principal">
                </div>

                <div class="iw-field">
                    <label>Descripción</label>
                    <textarea id="infowindow-description-${e}" 
                            placeholder="Ej. Revisar candados">${a.description||""}</textarea>
                </div>

                <div class="iw-row">
                    <div class="iw-field">
                        <label>Permanencia (min)</label>
                        <input type="number" id="infowindow-stay-${e}" min="0"
                            value="${a.stayTime||5}">
                    </div>
                    <div class="iw-field" style="${o}">
                        <label>Tránsito (min)</label>
                        <input type="number" id="infowindow-transit-${e}" min="0"
                            value="${a.transitTime||3}">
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

        </div>`}),window.currentInfoWindow.addListener("domready",()=>{const i=document.querySelector(`.custom-infowindow[data-current-index="${e}"]`);i&&i.addEventListener("input",s=>{const p=document.getElementById(`infowindow-name-${e}`),c=document.getElementById(`infowindow-description-${e}`),h=document.getElementById(`infowindow-stay-${e}`),v=document.getElementById(`infowindow-transit-${e}`);p&&(r[e].name=p.value),c&&(r[e].description=c.value),h&&(r[e].stayTime=parseInt(h.value)||0),v&&(r[e].transitTime=parseInt(v.value)||0),l&&l[e]&&(p&&(l[e].title=p.value),c&&(l[e].description=c.value))})}),window.currentInfoWindow.addListener("closeclick",()=>{typeof d=="function"&&d()}),window.currentInfoWindow.open(window.mapInstance,t)}async function N(t){const{AdvancedMarkerElement:e,PinElement:n}=await google.maps.importLibrary("marker"),a=r.length+1,o=new n({glyph:a.toString(),background:"#FBBC04",borderColor:"#137333",glyphColor:"white"}),i=new e({map:window.mapInstance,position:t,content:o.element,title:`Punto de control ${a}`});i.addListener("click",()=>{const s=l.indexOf(i);console.log("Marcador clickeado. Índice encontrado:",s),console.log("Total marcadores en array:",l.length),s!==-1?y(i,s):console.error("Error: El marcador clickeado no existe en checkpointMarkers.")}),r.push({latitude:t.lat(),longitude:t.lng(),checkpointOrder:a,name:`Punto ${a}`,stayTime:5,transitTime:a===1?0:3}),l.push(i),m(),w(),console.log("Checkpoints actuales:",r)}function m(){const t=document.getElementById("checkpoint-list-body");t.innerHTML="",r.forEach((e,n)=>{const a=n===0?'<span class="text-muted">---</span>':`${e.transitTime||0} min`,o=`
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
                    ${a}
                </td>
                <td class="text-end">
                    <button class="btn btn-sm btn-outline-danger border-0" 
                            onclick="removeCheckpoint(${n})" 
                            title="Eliminar punto">
                        <i class="bi bi-trash"></i> Eliminar
                    </button>
                </td>
            </tr>`;t.insertAdjacentHTML("beforeend",o)})}window.removeCheckpoint=function(t){l[t]&&l[t].setMap(null),r.splice(t,1),l.splice(t,1),r.forEach((e,n)=>e.order=n+1),x(),w(),m()};function x(){l.forEach((t,e)=>{const n=e+1,a=new google.maps.marker.PinElement({glyphText:n.toString(),background:"#FBBC04"});t.content=a.element,t.title=`Punto ${n}`,google.maps.event.clearInstanceListeners(t),t.addListener("click",()=>{y(t,e)})})}function w(){const t=r.map(e=>({lat:e.latitude,lng:e.longitude}));u?u.setPath(t):u=new google.maps.Polyline({path:t,geodesic:!0,strokeColor:"#FF0000",strokeOpacity:1,strokeWeight:3,map:window.mapInstance})}function D(){l.forEach(t=>t.setMap(null)),l=[],r=[],u&&u.setPath([]),m(),console.log("Ruta reseteada correctamente.")}function d(){const t=document.querySelector(".custom-infowindow");if(t){const e=parseInt(t.getAttribute("data-current-index"),10);if(!Number.isNaN(e)&&r[e]){const n=document.getElementById(`infowindow-name-${e}`),a=document.getElementById(`infowindow-description-${e}`),o=t.querySelectorAll('input[type="number"]');n&&(r[e].name=n.value),a&&(r[e].description=a.value),o.length>=2&&(r[e].stayTime=g(o[0].value,5),r[e].transitTime=g(o[1].value,3))}}C(I(),M(r))}async function O(){const t=f("#target-patrol-externalId").value;if(!S(r)){alert("Define al menos un punto activo en la ruta antes de confirmar.");return}if(r.some(a=>a.active!==!1&&!String(a.name??"").trim())){alert("Todos los puntos activos necesitan un nombre.");return}d();const e=I();L(e);const n=f("#btn-confirm-map");n&&(n.disabled=!0);try{await b(`/private/patrols/edit/${t}`)}finally{n&&(n.disabled=!1)}}const F=async()=>{let t=null;const e=localStorage.getItem("pending_checkpoints");if(e)try{t=JSON.parse(e),console.log("[MapPicker] Cargando puntos editados desde LocalStorage:",t)}catch(n){console.error("Error al parsear pending_checkpoints de LocalStorage:",n)}if(!t){const n=document.getElementById("checkpoints-data");if(!n||!n.value){console.warn("No se encontraron puntos pre-cargados en el DOM ni en LocalStorage.");return}try{t=JSON.parse(n.value),console.log("[MapPicker] LocalStorage vacío. Cargando puntos por defecto del servidor.")}catch(a){console.error("Error al parsear los puntos del input oculto:",a);return}}if(!(!t||t.length===0))try{const{AdvancedMarkerElement:n,PinElement:a}=await google.maps.importLibrary("marker"),o=new google.maps.LatLngBounds;r=[],l=[];for(const i of t){const s={lat:parseFloat(i.latitude),lng:parseFloat(i.longitude)};o.extend(s);const p=new a({glyph:i.checkpointOrder.toString(),background:"#FBBC04",borderColor:"#137333",glyphColor:"white"}),c=new n({map:window.mapInstance,position:s,content:p.element,title:i.name,gmpDraggable:!1});c.description=i.description||"",r.push({externalId:i.externalId,latitude:s.lat,longitude:s.lng,checkpointOrder:i.checkpointOrder,name:i.name,description:i.description,stayTime:i.stayTime,transitTime:i.minutesToReach}),l.push(c),c.addListener("click",()=>{y(c,i.checkpointOrder-1)})}w(),m(),window.mapInstance.fitBounds(o)}catch(n){console.error("Error al parsear los puntos ocultos:",n)}};async function W(){const t=document.getElementById("target-patrol-externalId").value;console.log(`[MapPicker] Navegando a patrol: ${t}`);const e=`/private/patrols/edit/${t}`;console.log(`[MapPicker] Cancelando edición en el mapa. Navegando a ${e}`),await b(e)}function j(){document.getElementById("btn-clear-path")?.addEventListener("click",()=>{confirm("¿Borrar todos los puntos?")&&D()}),f("#btn-confirm-map").addEventListener("click",O),f("#btn-cancel-path").addEventListener("click",W)}window.toggleDraggable=t=>{typeof d=="function"&&d();const e=l[t];e&&(e.gmpDraggable=!0,e.content&&(e.content.style.cursor="move",e.content.style.opacity="0.8"),window.infoWindowInstance&&window.infoWindowInstance.close(),e.addListener("dragend",n=>{const a=e.position,o=typeof a.lat=="function"?a.lat():a.lat,i=typeof a.lng=="function"?a.lng():a.lng;r[t].latitude=o,r[t].longitude=i,typeof d=="function"&&d(),e.content&&(e.content.style.opacity="1"),w(),m(),console.log(`Punto ${t} movido a: ${o}, ${i}`)}),alert("Ahora puedes arrastrar el marcador amarillo en el mapa."))};(async function(){console.log("[init] IIFE iniciado");const e=googleMapsConfig.apiKey;try{await P(e),T(),j()}catch(n){console.error("[site-map.js] Error al cargar la API de Google Maps:",n)}})();
