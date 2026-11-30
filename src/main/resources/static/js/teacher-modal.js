/*
 * The window of the teacher form (#teacherModal) of the list of teachers (templates/teachers/list.html): one window
 * for creating and editing.
 *
 * - Opened by the "Create" button: the form is emptied, also after an earlier failed save, and posts to /teachers.
 * - Opened by the edit button of a row (ADMIN and OWNER): the form gets the data of the row (data-edit-teacher-*
 *   attributes) and posts to /teachers/{id}.
 * - Opened by the server (data-open="true") after a failed save: the form already has the typed values and the
 *   errors, so the script does not touch it.
 *
 * The page has no window when the role has no right to create teachers; then the script does nothing.
 */
document.addEventListener('DOMContentLoaded', () => {
    setUpFormModal(document.getElementById('teacherModal'));
    setUpDeleteModal(document.getElementById('teacherDeleteModal'));
});

function setUpDeleteModal(modalElement) {

    if (modalElement === null) {
        return;
    }

    const form = modalElement.querySelector('form');
    const teacherName = modalElement.querySelector('#teacherDeleteName');

    modalElement.addEventListener('show.bs.modal', event => {

        const trigger = event.relatedTarget;

        teacherName.textContent = trigger.dataset.deleteTeacherName;
        form.action = modalElement.dataset.teachersUrl + '/' + trigger.dataset.deleteTeacherId + '/delete';

    });

}

function setUpFormModal(modalElement) {

    if (modalElement === null) {
        return;
    }

    const form = modalElement.querySelector('form');
    const title = modalElement.querySelector('.modal-title');
    const firstNameInput = form.querySelector('#firstName');
    const lastNameInput = form.querySelector('#lastName');
    const emailInput = form.querySelector('#email');
    const departmentSelect = form.querySelector('#departmentId');

    modalElement.addEventListener('show.bs.modal', event => {

        const trigger = event.relatedTarget;

        // Opened by the server after a failed save: keep what the server rendered.
        if (!trigger) {
            return;
        }

        form.querySelectorAll('.is-invalid').forEach(field => field.classList.remove('is-invalid'));

        const teacherId = trigger.dataset.editTeacherId;

        if (teacherId) {
            title.textContent = modalElement.dataset.editTitle;
            form.action = modalElement.dataset.teachersUrl + '/' + teacherId;
            firstNameInput.value = trigger.dataset.editTeacherFirstName;
            lastNameInput.value = trigger.dataset.editTeacherLastName;
            emailInput.value = trigger.dataset.editTeacherEmail;
            departmentSelect.value = trigger.dataset.editTeacherDepartmentId;
        } else {
            title.textContent = modalElement.dataset.createTitle;
            form.action = modalElement.dataset.teachersUrl;
            firstNameInput.value = '';
            lastNameInput.value = '';
            emailInput.value = '';
            departmentSelect.value = '';
        }

    });

    if (modalElement.dataset.open === 'true') {
        bootstrap.Modal.getOrCreateInstance(modalElement).show();
    }

}
