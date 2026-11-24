/*
 * The modal window of the group form (templates/groups/list.html).
 *
 * - Opened by the "Create" button: the form is empty and has no errors.
 * - Opened by the server (data-open="true") after a failed save: the form already has the typed values and the
 *   errors, so the script does not touch it.
 *
 * A window that the page does not have (the role has no right to it) is skipped.
 */
document.addEventListener('DOMContentLoaded', () => {

    const modalElement = document.getElementById('groupModal');

    if (modalElement === null) {
        return;
    }

    const form = modalElement.querySelector('form');
    const nameInput = form.querySelector('#name');
    const facultySelect = form.querySelector('#facultyId');

    modalElement.addEventListener('show.bs.modal', event => {

        // Opened by the server after a failed save: keep what the server rendered.
        if (!event.relatedTarget) {
            return;
        }

        form.querySelectorAll('.is-invalid').forEach(field => field.classList.remove('is-invalid'));

        nameInput.value = '';
        facultySelect.value = '';

    });

    if (modalElement.dataset.open === 'true') {
        bootstrap.Modal.getOrCreateInstance(modalElement).show();
    }

});
