import { navigateTo } from "../../navigation-handler";

const qs = (s) => document.querySelector(s);

function createPatrol () {
  navigateTo('/private/patrols/create', true);
}

function bindEvents() {
  const createPatrolBtn = qs('#addPatrolBtn');
  if (createPatrolBtn) {
        createPatrolBtn.addEventListener('click', createPatrol);
  }
}

(function init () {
  bindEvents();
})();