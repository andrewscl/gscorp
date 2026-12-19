import { fetchWithAuth } from '../../auth.js';
import { navigateTo } from '../../navigation-handler.js';
import { displayAlert } from '../../shared/display-alert.js';

const qs  = (s) => document.querySelector(s);

async function onClickCreate(e) {
    e.preventDefault();

    const btn = e.target;
    btn.disabled = true; // Deshabilitar el botón para evitar múltiples clics

    // Contenedor de alertas
    const alertSuccess = qs('.alert-success');
    const alertError = qs('.alert-error');

    // Buscamos directamente en todo el documento activo todos los inputs de horarios
    const inputsHorarios = document.querySelectorAll('#patrolSchedulesList .schedule-input');
    
    // Mapeamos los valores escribiendo explícitamente la lógica sin funciones auxiliares intermedias
    const scheduleTimesArray = Array.from(inputsHorarios)
                                    .map(input => input.value)
                                    .filter(val => val && val.trim() !== "");

    //Generar payload dinámico con los datos del formulario
    const payload = {
    siteExternalId : qs('#siteExternalId')?.value,
    name : qs('#patrolName')?.value?.trim(),
    description : qs('#patrolDescription')?.value?.trim(),
    contingency : qs('#contingency')?.checked,
    dayFrom : Number(qs('#dayFrom')?.value),
    dayTo : Number(qs('#dayTo')?.value),
    // Recolectar Array de Horarios
    scheduleTimes : scheduleTimesArray,
    };

    // Validaciones
    if (!payload.siteExternalId || !payload.name ||
        !payload.dayFrom || !payload.dayTo) {
        displayAlert(alertError,
            'Por favor, complete todos los campos obligatorios.');
        btn.disabled = false;
        return;
    }

    try {
        const response = await fetchWithAuth('/api/patrols/create', {
            method: 'POST',
            headers: {'Content-Type':'application/json'},
            body: JSON.stringify(payload)
        });

        // Verificar respuesta del servidor
        if (!response.ok) {
            btn.disabled = false; // Rehabilitar el botón para permitir reintentos
            const errorData = await response.json(); // Intentar capturar un mensaje detallado
            displayAlert(alertError,
                    `Error: ${errorData.message || 'Ocurrió un problema al enviar el formulario.'}`);
            return;
        }

        displayAlert(alertSuccess, '¡Formulario enviado correctamente!'); // Mostrar alerta de éxito

        setTimeout(() => {
            navigateTo('/private/patrols/list'); // recarga el listado
        }, 3000);

    } catch (error) {
        // Manejo de errores de red u otros errores inesperados
        console.error(`[onClickCreate] Ocurrio un problema: ${error.message}`, error);
        displayAlert(alertError, 'Error inesperado. Intente más tarde.');
        btn.disabled = false; // Rehabilitar el botón para permitir reintentos
    }

}


// funcion cancelar
export async function onClickCancel(e, message = 'La operación ha sido cancelada.') {
    if (e && e.preventDefault) e.preventDefault();

    const alertCancel = qs('.alert-cancel');
    displayAlert(alertCancel, message);

    setTimeout(() => {
        navigateTo('/private/patrols/list');
    }, 2000); // Bajé a 2s para que no sea tan lenta la espera
}


// --- Lógica de schedules ---
export function onClickAddTimeSchedule(e) {
    e.preventDefault();
    const container = qs('#patrolSchedulesList');
    const div = document.createElement('div');
    div.className = 'schedule';
    div.innerHTML = `
        <input type="time" name="scheduleTime[]" class="schedule-input" required />
        <button type="button" class="btn-mini btn-remove">Eliminar</button>
    `;
    container.appendChild(div);
}


// --- Lógica de checkpoints ---
export function onClickAddCheckpoint(e) {
    e.preventDefault();
    const container = qs('#checkpointsList');
    if(!container) return; // Validación de seguridad

    const div = document.createElement('div');
    div.className = 'checkpoint-item';
    div.innerHTML = `
        <input type="text" name="checkpointName[]"
                placeholder="Nombre del punto (ej: Bodega A)" required />
        <button type="button" class="btn-mini btn-remove">Eliminar</button>
    `;
    container.appendChild(div);
}


// Manejador genérico para eliminar elementos
export function onClickRemoveItem(e) {
    // Verificamos si el clic fue en un botón de eliminar
    const isRemoveButton = e.target.classList.contains('btn-remove') || 
                           e.target.classList.contains('btn-remove-schedule');

    if (isRemoveButton) {
        // Usamos .closest() para encontrar el contenedor del ítem 
        // y asegurarnos de borrar el div correcto (checkpoint-item o schedule)
        const itemToRemove = e.target.closest('.checkpoint-item, .schedule');
        if (itemToRemove) {
            itemToRemove.remove();
        }
    }
}


function bindEvents() {
    const createBtn = qs('#submit');
    if(createBtn) {
        createBtn.addEventListener('click', onClickCreate);
    }
    const cancelBtn = qs('#cancel');
    if(cancelBtn) {
        cancelBtn.addEventListener('click', onClickCancel);
    }
    qs('#addTimeScheduleBtn')?.addEventListener('click', onClickAddTimeSchedule);
    qs('#addCheckpointBtn')?.addEventListener('click', onClickAddCheckpoint);
    qs('#checkpointsList')?.addEventListener('click', onClickRemoveItem);
    qs('#patrolSchedulesList')?.addEventListener('click', onClickRemoveItem);
}

(function init() {
    bindEvents();
})();