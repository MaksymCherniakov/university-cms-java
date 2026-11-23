/*
 * The modal window of the subject form (templates/subjects/list.html): one window for creating and editing.
 *
 * - Opened by the "Subjects" button: the form is empty and posts to /subjects (create).
 * - Opened by the edit button of a row: the form gets the values of the row (data-subject-* attributes) and posts to
 *   /subjects/{id} (update).
 * - Opened by the server (data-open="true") after a failed save: the form already has the typed values and the errors,
 *   so the script does not touch it.
 */
document.addEventListener('DOMContentLoaded', () => {

    const modalElement = document.getElementById('subjectModal');

    if (modalElement === null) {
        return;
    }

    const form = modalElement.querySelector('form');
    const title = modalElement.querySelector('.modal-title');
    const nameInput = form.querySelector('#name');
    const codeInput = form.querySelector('#code');
    const departmentSelect = form.querySelector('#departmentId');

    modalElement.addEventListener('show.bs.modal', event => {

        const trigger = event.relatedTarget;

        // Opened by the server after a failed save: keep what the server rendered.
        if (!trigger) {
            return;
        }

        form.querySelectorAll('.is-invalid').forEach(field => field.classList.remove('is-invalid'));

        const subjectId = trigger.dataset.subjectId;

        if (subjectId) {
            title.textContent = modalElement.dataset.editTitle;
            form.action = modalElement.dataset.subjectsUrl + '/' + subjectId;
            nameInput.value = trigger.dataset.subjectName;
            codeInput.value = trigger.dataset.subjectCode;
            departmentSelect.value = trigger.dataset.subjectDepartmentId;
        } else {
            title.textContent = modalElement.dataset.createTitle;
            form.action = modalElement.dataset.subjectsUrl;
            nameInput.value = '';
            codeInput.value = '';
            departmentSelect.value = '';
        }

    });

    if (modalElement.dataset.open === 'true') {
        bootstrap.Modal.getOrCreateInstance(modalElement).show();
    }

});
