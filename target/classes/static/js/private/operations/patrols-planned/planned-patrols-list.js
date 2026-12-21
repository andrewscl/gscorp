const n=e=>document.querySelector(e);(function(){bindEvents(),n(".patrols-planned-table")?.addEventListener("keydown",t=>{t.key==="Enter"&&t.target.matches("tr[data-path]")&&t.target.click()})})();
