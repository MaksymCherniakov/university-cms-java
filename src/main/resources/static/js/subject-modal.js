/*
 * The modal windows of the page of subjects (templates/subjects/list.html).
 *
 * 1. The window of the subject form (#subjectModal): one window for creating and editing.
 *    - Opened by the "Subjects" button: the form is empty and posts to /subjects (create).
 *    - Opened by the edit button of a row: the form gets the values of the row (data-subject-* attributes) and posts
 *      to /subjects/{id} (update).
 *    - Opened by the server (data-open="true") after a failed save: the form already has the typed values and the
 *      errors, so the script does not touch it.
 * 2. The window that asks for the confirmation of deleting (#subjectDeleteModal), only for ADMIN and OWNER: it gets
 *    the name of the subject and the address /subjects/{id}/delete from the delete button of the row.
 *
 * A window that the page does not have (the role has no right to it) is skipped.
 */
document.addEventListener('DOMContentLoaded', () => {
    setUpFormModal(document.getElementById('subjectModal'));
    setUpDeleteModal(document.getElementById('subjectDeleteModal'));
});

function setUpFormModal(modalElement) {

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

}

function setUpDeleteModal(modalElement) {

    if (modalElement === null) {
        return;
    }

    const form = modalElement.querySelector('form');
    const subjectName = modalElement.querySelector('#subjectDeleteName');

    modalElement.addEventListener('show.bs.modal', event => {

        const trigger = event.relatedTarget;

        subjectName.textContent = trigger.dataset.deleteSubjectName;
        form.action = modalElement.dataset.subjectsUrl + '/' + trigger.dataset.deleteSubjectId + '/delete';

    });

}
