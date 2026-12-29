import { fetchWithAuth } from '../../auth.js';
import { navigateTo } from '../../navigation-handler.js';
import { initTabPanels } from '../../shared/tabs-handler.js'
import { displayAlert } from '../../shared/display-alert.js' 

console.log('edit-employee.js cargado');

const qs  = (s) => document.querySelector(s);
const alertSuccess = qs('.alert-success');
const alertError = qs('.alert-error');
const alertCancel = qs('.alert-warning');


/* --- Editar empleado --- */
async function onSubmitEdit(e) {
  e.preventDefault();

  const id                  = qs('#employeeId')?.value?.trim();
  const externalId          = qs('#employeeExternalId')?.value?.trim();
  const name                = qs('#employeeName')?.value?.trim();
  const fatherSurname       = qs('#employeeFatherSurname')?.value?.trim() || null;
  const motherSurname       = qs('#employeeMotherSurname')?.value?.trim() || null;
  const rut                 = qs('#employeeRut')?.value?.trim() || null;
  const mail                = qs('#employeeMail')?.value?.trim() || null;
  const phone               = qs('#employeePhone')?.value?.trim() || null;
  const secondaryPhone      = qs('#employeeSecondaryPhone')?.value?.trim() || null;
  const gender              = qs('#employeeGender')?.value?.trim() || null;
  const nationalityId       = qs('#employeeNationality')?.value?.trim() || null;
  const maritalStatus       = qs('#employeeMaritalStatus')?.value?.trim() || null;
  const studyLevel          = qs('#employeeStudyLevel')?.value?.trim() || null;
  
  // Profesiones asociadas (select múltiple)
  let professionIds = [];
  const professionsSelect = qs('#employeeProfessions');
  if (professionsSelect) {
    professionIds = Array.from(professionsSelect.selectedOptions).map(opt => opt.value).filter(Boolean);
  }

  const previtionalSystem   = qs('#employeePrevitionalSystem')?.value?.trim() || null;
  const pensionEntity       = qs('#employeePensionEntity')?.value?.trim() || null;  
  const healthSystem        = qs('#employeeHealthSystem')?.value?.trim() || null;
  const healthEntity        = qs('#employeeHealthEntity')?.value?.trim() || null;
  const paymentMethod       = qs('#employeePaymentMethod')?.value?.trim() || null;
  const bankId              = qs('#employeeBank')?.value?.trim() || null;
  const bankAccountType     = qs('#employeeBankAccountType')?.value?.trim() || null;
  const bankAccountNumber   = qs('#employeeBankAccountNumber')?.value?.trim() || null;
  const contractType        = qs('#employeeContractType')?.value?.trim() || null;
  const workSchedule        = qs('#employeeWorkSchedule')?.value?.trim() || null;
  const shiftSystem         = qs('#employeeShiftSystem')?.value?.trim() || null;
  const shiftPatternId      = qs('#employeeShiftPattern')?.value?.trim() || null;
  const positionId          = qs('#employeePositionId')?.value?.trim() || null;
  const address             = qs('#employeeAddress')?.value?.trim() || null;
  const hireDate            = qs('#employeeHireDate')?.value || null;
  const birthDate           = qs('#employeeBirthDate')?.value || null;
  const exitDate            = qs('#employeeExitDate')?.value || null;

  const projectExternalIds = Array.from(
    document.querySelectorAll('input[name="projectExternalIds"]:checked')
  ).map(input => input.value);

  const photoInput = qs('#employeePhotoInput');
  let photo = null;
  if (photoInput && photoInput.files && photoInput.files[0]) {
    photo = photoInput.files[0];
  }

  try {
    // FormData para soportar archivo y campos complejos
    const formData = new FormData();
    formData.append('name', name);

    if (fatherSurname) formData.append('fatherSurname', fatherSurname);
    if (motherSurname) formData.append('motherSurname', motherSurname);
    if (photo) formData.append('photo', photo);
    if (rut) formData.append('rut', rut);
    if (mail) formData.append('mail', mail);
    if (phone) formData.append('phone', phone);
    if (secondaryPhone) formData.append('secondaryPhone', secondaryPhone);
    if (gender) formData.append('gender', gender);
    if (nationalityId) formData.append('nationalityId', nationalityId);
    if (maritalStatus) formData.append('maritalStatus', maritalStatus);
    if (studyLevel) formData.append('studyLevel', studyLevel);
    if (Array.isArray(professionIds) && professionIds.length > 0) {
      professionIds.forEach(id => formData.append('professionIds', id)); // MULTI
    }
    if (previtionalSystem) formData.append('previtionalSystem', previtionalSystem);
    if (pensionEntity) formData.append('pensionEntity', pensionEntity);
    if (healthSystem) formData.append('healthSystem', healthSystem);
    if (healthEntity) formData.append('healthEntity', healthEntity);
    if (paymentMethod) formData.append('paymentMethod', paymentMethod);
    if (bankId) formData.append('bankId', bankId);
    if (bankAccountType) formData.append('bankAccountType', bankAccountType);
    if (bankAccountNumber) formData.append('bankAccountNumber', bankAccountNumber);
    if (contractType) formData.append('contractType', contractType);
    if (workSchedule) formData.append('workSchedule', workSchedule);
    if (shiftSystem) formData.append('shiftSystem', shiftSystem);
    if (shiftPatternId) formData.append('shiftPatternId', shiftPatternId);
    if (positionId) formData.append('positionId', positionId);
    if (address) formData.append('address', address);
    if (hireDate) formData.append('hireDate', hireDate);
    if (birthDate) formData.append('birthDate', birthDate);
    if (exitDate) formData.append('exitDate', exitDate);

    // Proyectos asociados (MULTI)
    projectExternalIds.forEach(
        id => formData.append('projectExternalIds', id)
    );
    console.log('Project External IDs:', formData.getAll('projectExternalIds'));

    // Ajusta el endpoint si en tu backend usas otro
    const res = await fetchWithAuth(`/api/employees/update/${externalId}`, {
      method: 'PATCH',
      body: formData
    });

    if (!res.ok) {
        const raw = await res.text().catch(() => '');
        let msg = raw;
        try {
            const data = JSON.parse(raw);
            msg = data.detail || data.message || data.error;
        } catch { /* la respuesta no es JSON */ }
        throw new Error(msg || 'No se pudo actualizar el empleado');
    }

    displayAlert(alertSuccess, 'Empleado actualizado correctamente', 2500);
    setTimeout(() => { navigateTo('/private/employees/table-view'); }, 1500);
  } catch (e2) {
    console.error('[edit-employee] guardar', e2);
    displayAlert(alertError, e2.message, 5000);
  }
}

const onCancelEdit = () => {
    displayAlert(alertCancel, 'La edición del empleado ha sido cancelada.', 2000);
    setTimeout(() => navigateTo('/private/employees/table-view', true), 2000);
};


// 🚀 1. El botón solo abre la ventana del sistema operativo
const onchangePhoto = () => {
    const photoInput = qs('#employeePhotoInput');
    if (photoInput) {
        photoInput.click();
    }
};

// 🚀 2. Esta nueva función procesa el archivo binario y actualiza la vista previa
const handlePhotoFileChange = function() {
    const photoPreview = qs('#employeePhotoPreview');
    const file = this.files[0]; // 'this' hace referencia al #employeePhotoInput

    if (file && photoPreview) {
        const reader = new FileReader();
        reader.onload = function(e) {
            photoPreview.src = e.target.result; // Cambia la foto en pantalla al instante
        };
        reader.readAsDataURL(file);
    }
};


const createInviteAccount = async () => {
    const createInviteAccountBtn = qs('#createInviteAccount');
    if(createInviteAccountBtn) createInviteAccountBtn.disabled = true;

    const employeeExternalId = qs('#employeeExternalId')?.value?.trim() || null;

    if (!employeeExternalId) {
        displayAlert(alertError, 'Se requiere el employeeId para crear el usuario.');
        if(createInviteAccountBtn) createInviteAccountBtn.disabled = false;
        return;
    }
    navigateTo(`/private/users/invite-by-user/${employeeExternalId}`);
}


function bindEditEmployee() {
    const submitBtn = qs('.btn-primary');
    if (submitBtn) {
        submitBtn.addEventListener('click', onSubmitEdit);
    }
    const backBtn = qs('.btn-secondary');
    if (backBtn) {
        backBtn.addEventListener('click', onCancelEdit);
    }
    const changePhotoBtn = qs('#changePhotoBtn');
    if (changePhotoBtn) {
        changePhotoBtn.addEventListener('click', onchangePhoto);
    }
    // 🚀 3. Amarra de forma independiente el cambio de archivo al input oculto
    const photoInput = qs('#employeePhotoInput');
    if (photoInput) {
        photoInput.addEventListener('change', handlePhotoFileChange);
    }

    const createInviteAccountBtn = qs('#createInviteAccount');
    if (createInviteAccountBtn) {
        createInviteAccountBtn.addEventListener('click', createInviteAccount);
    }

}


(async function init() {
    initTabPanels();
    bindEditEmployee();
})();
