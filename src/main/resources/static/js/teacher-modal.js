/*
 * The window of the teacher form (#teacherModal) of the list of teachers (templates/teachers/list.html).
 *
 * - Opened by the "Create" button: the form is emptied, also after an earlier failed save.
 * - Opened by the server (data-open="true") after a failed save: the form already has the typed values and the
 *   errors, so the script does not touch it.
 *
 * The page has no window when the role has no right to create teachers; then the script does nothing.
 */
document.addEventListener('DOMContentLoaded', () => {
    setUpFormModal(document.getElementById('teacherModal'));
});

function setUpFormModal(modalElement) {

    if (modalElement === null) {
        return;
    }

    const form = modalElement.querySelector('form');

    modalElement.addEventListener('show.bs.modal', event => {

        // Opened by the server after a failed save: keep what the server rendered.
        if (!event.relatedTarget) {
            return;
        }

        form.querySelectorAll('.is-invalid').forEach(field => field.classList.remove('is-invalid'));
        form.querySelectorAll('input:not([type="hidden"]), select').forEach(field => field.value = '');

    });

    if (modalElement.dataset.open === 'true') {
        bootstrap.Modal.getOrCreateInstance(modalElement).show();
    }

}
