import { defineConfig } from 'vite';
import path from 'path';

export default defineConfig({
  build: {
    outDir: '../src/main/resources/static/js',
    emptyOutDir: true,
    preserveEntrySignatures: 'exports-only',
    rollupOptions: {
      input: {
        'shared/sync-header-height': path.resolve(__dirname, './src/shared/sync-header-height.js'),
        'shared/tabs-handler': path.resolve(__dirname, './src/shared/tabs-handler.js'),
        'shared/display-alert': path.resolve(__dirname, './src/shared/display-alert.js'),
        'shared/dom-utils': path.resolve(__dirname, './src/shared/dom-utils.js'),
        'shared/insert-select': path.resolve(__dirname, './src/shared/insert-select.js'),
        'shared/insert-checkbox': path.resolve(__dirname, './src/shared/insert-checkbox.js'),

        'shared/maps/googlemaps-loader': path.resolve(__dirname, './src/shared/maps/googlemaps-loader.js'),
        'shared/maps/init-map': path.resolve(__dirname, './src/shared/maps/init-map.js'),
        'shared/maps/map-utils': path.resolve(__dirname, './src/shared/maps/map-utils.js'),
        'shared/maps/advanced-marker': path.resolve(__dirname, './src/shared/maps/advanced-marker.js'),
        'shared/maps/enable-marker-drag': path.resolve(__dirname, './src/shared/maps/enable-marker-drag.js'),

        'auth': path.resolve(__dirname, './src/auth.js'),
        'auth/define-password': path.resolve(__dirname, './src/auth/define-password.js'),
        'auth/forgot-password': path.resolve(__dirname, './src/auth/forgot-password.js'),
        'auth/reestablish-password': path.resolve(__dirname, './src/auth/reestablish-password.js'),

        'contact': path.resolve(__dirname, './src/contact.js'),
        'init-router': path.resolve(__dirname, './src/init-router.js'),
        'mega-menu': path.resolve(__dirname, './src/mega-menu.js'),
        'navigation-handler': path.resolve(__dirname, './src/navigation-handler.js'),
        'router': path.resolve(__dirname, './src/router.js'),
        'signin': path.resolve(__dirname, './src/signin.js'),
        'signup': path.resolve(__dirname, './src/signup.js'),
        'slideshow-video': path.resolve(__dirname, './src/slideshow-video.js'),
        'chat/chat': path.resolve(__dirname, './src/chat/chat.js'),
        'private/admin/roles/create-role': path.resolve(__dirname, './src/private/admin/roles/create-role.js'),
        'private/admin/roles/edit-role': path.resolve(__dirname, './src/private/admin/roles/edit-role.js'),

        'private/admin/companies/companies-list': path.resolve(__dirname, './src/private/admin/companies/companies-list.js'),
        'private/admin/companies/create-company': path.resolve(__dirname, './src/private/admin/companies/create-company.js'),
        'private/admin/companies/view-company': path.resolve(__dirname, './src/private/admin/companies/view-company.js'),

        'private/admin/users/create-user': path.resolve(__dirname, './src/private/admin/users/create-user.js'),
        'private/admin/users/edit-user': path.resolve(__dirname, './src/private/admin/users/edit-user.js'),
        'private/admin/users/users-table': path.resolve(__dirname, './src/private/admin/users/users-table.js'),
        'private/admin/users/invite-user': path.resolve(__dirname, './src/private/admin/users/invite-user.js'),
        'private/admin/users/view-user': path.resolve(__dirname, './src/private/admin/users/view-user.js'),

        'private/attendance/attendance': path.resolve(__dirname, './src/private/attendance/attendance.js'),
        'private/attendance/attendance-table': path.resolve(__dirname, './src/private/attendance/attendance-table.js'),
        'private/attendance/employee-attendances-list': path.resolve(__dirname, './src/private/attendance/employee-attendances-list.js'),

        'private/menu/private-menu': path.resolve(__dirname, './src/private/menu/private-menu.js'),

        'private/clients/create-client': path.resolve(__dirname, './src/private/clients/create-client.js'),
        'private/clients/edit-client': path.resolve(__dirname, './src/private/clients/edit-client.js'),
        'private/clients/view-client': path.resolve(__dirname, './src/private/clients/view-client.js'),
        'private/clients/clients-table': path.resolve(__dirname, './src/private/clients/clients-table.js'),

        'private/sites/create-site': path.resolve(__dirname, './src/private/sites/create-site.js'),
        'private/sites/edit-site': path.resolve(__dirname, './src/private/sites/edit-site.js'),
        'private/sites/set-coordinates': path.resolve(__dirname, './src/private/sites/set-coordinates.js'),
        'private/sites/sites-map': path.resolve(__dirname, './src/private/sites/sites-map.js'),
        'private/sites/sites-table': path.resolve(__dirname, './src/private/sites/sites-table.js'),
        'private/sites/start-sites-map': path.resolve(__dirname, './src/private/sites/start-sites-map.js'),
        'private/sites/view-site': path.resolve(__dirname, './src/private/sites/view-site.js'),

        'private/operations/site-zones/create-site-zone': path.resolve(__dirname, './src/private/operations/site-zones/create-site-zone.js'),

        'private/admin/projects/create-project': path.resolve(__dirname, './src/private/admin/projects/create-project.js'),
        'private/admin/projects/edit-project': path.resolve(__dirname, './src/private/admin/projects/edit-project.js'),
        'private/admin/projects/view-project': path.resolve(__dirname, './src/private/admin/projects/view-project.js'),
        'private/admin/projects/projects-list': path.resolve(__dirname, './src/private/admin/projects/projects-list.js'),

        'private/employees/create-employee': path.resolve(__dirname, './src/private/employees/create-employee.js'),
        'private/employees/view-employee': path.resolve(__dirname, './src/private/employees/view-employee.js'),
        'private/employees/edit-employee': path.resolve(__dirname, './src/private/employees/edit-employee.js'),
        'private/employees/employees-table': path.resolve(__dirname, './src/private/employees/employees-table.js'),
        'private/employees/employee-table-update': path.resolve(__dirname, './src/private/employees/employee-table-update.js'),

        'private/banks/create-bank': path.resolve(__dirname, './src/private/banks/create-bank.js'),
        'private/positions/create-position': path.resolve(__dirname, './src/private/positions/create-position.js'),
        'private/positions/edit-position': path.resolve(__dirname, './src/private/positions/edit-position.js'),

        'private/configuration/hr-document-types/hr-document-types-list': path.resolve(__dirname, './src/private/configuration/hr-document-types/hr-document-types-list.js'),
        'private/configuration/hr-document-types/create-hr-document-type': path.resolve(__dirname, './src/private/configuration/hr-document-types/create-hr-document-type.js'),

        'private/configuration/shift-patterns/shift-patterns-list': path.resolve(__dirname, './src/private/configuration/shift-patterns/shift-patterns-list.js'),
        'private/configuration/shift-patterns/view-shift-pattern': path.resolve(__dirname, './src/private/configuration/shift-patterns/view-shift-pattern.js'),
        'private/configuration/shift-patterns/edit-shift-pattern': path.resolve(__dirname, './src/private/configuration/shift-patterns/edit-shift-pattern.js'),
        'private/configuration/shift-patterns/create-shift-pattern': path.resolve(__dirname, './src/private/configuration/shift-patterns/create-shift-pattern.js'),

        'private/professions/create-profession': path.resolve(__dirname, './src/private/professions/create-profession.js'),
        'private/nationalities/edit-nationality': path.resolve(__dirname, './src/private/nationalities/edit-nationality.js'),
        'private/nationalities/create-nationality': path.resolve(__dirname, './src/private/nationalities/create-nationality.js'),

        'private/shift-requests/view-shift-request': path.resolve(__dirname, './src/private/shift-requests/view-shift-request.js'),
        'private/shift-requests/edit-shift-request': path.resolve(__dirname, './src/private/shift-requests/edit-shift-request.js'),
        'private/shift-requests/create-shift-request': path.resolve(__dirname, './src/private/shift-requests/create-shift-request.js'),
        'private/shift-requests/shift-request-table': path.resolve(__dirname, './src/private/shift-requests/shift-request-table.js'),
        'private/shift-requests/shift-request-table-update': path.resolve(__dirname, './src/private/shift-requests/shift-request-table-update.js'),

        'private/operations/shift-assignments/shift-assignments-list': path.resolve(__dirname, './src/private/operations/shift-assignments/shift-assignments-list.js'),
        'private/operations/shift-assignments/create-shift-assignment': path.resolve(__dirname, './src/private/operations/shift-assignments/create-shift-assignment.js'),
        'private/operations/shift-assignments/view-shift-assignment': path.resolve(__dirname, './src/private/operations/shift-assignments/view-shift-assignment.js'),
        'private/operations/shift-assignments/edit-shift-assignment': path.resolve(__dirname, './src/private/operations/shift-assignments/edit-shift-assignment.js'),
        'private/operations/shift-assignments/close-shift-assignment': path.resolve(__dirname, './src/private/operations/shift-assignments/close-shift-assignment.js'),

        'private/shifts/create-shift': path.resolve(__dirname, './src/private/shifts/create-shift.js'),
        'private/operations/shifts/employee-shifts-list': path.resolve(__dirname, './src/private/operations/shifts/employee-shifts-list.js'),


        'private/operations/shifts/shifts-list': path.resolve(__dirname, './src/private/operations/shifts/shifts-list.js'),
        'private/operations/shifts/view-shift': path.resolve(__dirname, './src/private/operations/shifts/view-shift.js'),
        'private/operations/shifts/shifts-map': path.resolve(__dirname, './src/private/operations/shifts/shifts-map.js'),

        'private/site-visits/view-site-visit': path.resolve(__dirname, './src/private/site-visits/view-site-visit.js'),
        'private/site-visits/create-site-visit': path.resolve(__dirname, './src/private/site-visits/create-site-visit.js'),
        'private/site-visits/edit-site-visit': path.resolve(__dirname, './src/private/site-visits/edit-site-visit.js'),
        'private/site-visits/site-visit-table': path.resolve(__dirname, './src/private/site-visits/site-visit-table.js'),
        'private/site-visits/site-visit-table-update': path.resolve(__dirname, './src/private/site-visits/site-visit-table-update.js'),
        'private/incidents/create-incident': path.resolve(__dirname, './src/private/incidents/create-incident.js'),
        'private/incidents/view-incident': path.resolve(__dirname, './src/private/incidents/view-incident.js'),
        'private/incidents/edit-incident': path.resolve(__dirname, './src/private/incidents/edit-incident.js'),
        'private/client-accounts/create-client-account': path.resolve(__dirname, './src/private/client-accounts/create-client-account.js'),
        'private/client-accounts/edit-client-account': path.resolve(__dirname, './src/private/client-accounts/edit-client-account.js'),
        'private/forecast/forecast-table': path.resolve(__dirname, './src/private/forecast/forecast-table.js'),
        'private/forecast/create-forecast': path.resolve(__dirname, './src/private/forecast/create-forecast.js'),

        'private/patrols/patrols-table': path.resolve(__dirname, './src/private/patrols/patrols-table.js'),
        'private/patrols/create-patrol': path.resolve(__dirname, './src/private/patrols/create-patrol.js'),
        'private/patrols/edit-patrol': path.resolve(__dirname, './src/private/patrols/edit-patrol.js'),
        'private/patrols/view-patrol': path.resolve(__dirname, './src/private/patrols/view-patrol.js'),
        'private/patrols/patrol-map-picker': path.resolve(__dirname, './src/private/patrols/patrol-map-picker.js'),

        'private/operations/patrols-planned/view-patrol-planned': path.resolve(__dirname, './src/private/operations/patrols-planned/view-patrol-planned.js'),
        'private/operations/patrols-planned/planned-patrols-list': path.resolve(__dirname, './src/private/operations/patrols-planned/planned-patrols-list.js'),

        'private/mobile/dashboard/patrol-dashboard': path.resolve(__dirname, './src/private/mobile/dashboard/patrol-dashboard.js'),
        'private/mobile/dashboard/attendance-card': path.resolve(__dirname, './src/private/mobile/dashboard/attendance-card.js'),
        'private/mobile/dashboard/operational-card': path.resolve(__dirname, './src/private/mobile/dashboard/operational-card.js'),

        'private/mobile/ops/patrol-exe/patrol-execution': path.resolve(__dirname, './src/private/mobile/ops/patrol-exe/patrol-execution.js'),
        'private/mobile/ops/patrol-exe/patrol-common': path.resolve(__dirname, './src/private/mobile/ops/patrol-exe/patrol-common.js'),
        'private/mobile/ops/patrol-exe/patrol-map': path.resolve(__dirname, './src/private/mobile/ops/patrol-exe/patrol-map.js'),
        'private/mobile/ops/patrol-exe/patrol-photos': path.resolve(__dirname, './src/private/mobile/ops/patrol-exe/patrol-photos.js'),

        'private/mobile/dashboard/administrative-card': path.resolve(__dirname, './src/private/mobile/dashboard/administrative-card.js'),

        'private/hr/hr-dashboard': path.resolve(__dirname, './src/private/hr/hr-dashboard.js'),
        'private/operations/kpi/operational-distribution-card': path.resolve(__dirname, './src/private/operations/kpi/operational-distribution-card.js'),
        'private/admin/dashboard/admin-dashboard': path.resolve(__dirname, './src/private/admin/dashboard/admin-dashboard.js'),

        'private/hr/employee-terminations/termination-requests-list': path.resolve(__dirname, './src/private/hr/employee-terminations/termination-requests-list.js'),
        'private/hr/employee-terminations/create-termination-request': path.resolve(__dirname, './src/private/hr/employee-terminations/create-termination-request.js'),
        'private/hr/employee-terminations/manage-termination-request': path.resolve(__dirname, './src/private/hr/employee-terminations/manage-termination-request.js'),
        'private/hr/employee-terminations/view-termination-request': path.resolve(__dirname, './src/private/hr/employee-terminations/view-termination-request.js')

      },
      output: {
        format: 'esm',
        entryFileNames: '[name].js',
        chunkFileNames: 'chunks/[name]-[hash].js',
      }
    }
  }
});
