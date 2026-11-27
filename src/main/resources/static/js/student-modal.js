/*
 * The window of the student form (#studentModal) of the list of students (templates/students/list.html): one window
 * for creating and editing.
 *
 * - Opened by the "Create" button: the form is emptied, also after an earlier failed save, and posts to /students.
 * - Opened by the edit button of a row (ADMIN and OWNER): the form gets the data of the row (data-edit-student-*
 *   attributes), posts to /students/{id} and hides the group: the group is changed by assigning.
 * - Opened by the server (data-open="true") after a failed save: the form already has the typed values and the
 *   errors, so the script does not touch it.
 *
 * The page has no window when the role has no right to create students; then the script does nothing.
 */
document.addEventListener('DOMContentLoaded', () => {
    setUpFormModal(document.getElementById('studentModal'));
    setUpDeleteModal(document.getElementById('studentDeleteModal'));
});

/*
 * The window that asks for the confirmation of deleting (#studentDeleteModal), only for ADMIN and OWNER: it gets the
 * name of the student and the address /students/{id}/delete from the delete button of the row.
 */
function setUpDeleteModal(modalElement) {

    if (modalElement === null) {
        return;
    }

    const form = modalElement.querySelector('form');
    const studentName = modalElement.querySelector('#studentDeleteName');

    modalElement.addEventListener('show.bs.modal', event => {

        const trigger = event.relatedTarget;

        studentName.textContent = trigger.dataset.deleteStudentName;
        form.action = modalElement.dataset.studentsUrl + '/' + trigger.dataset.deleteStudentId + '/delete';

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
    const groupSelect = form.querySelector('#groupId');
    const groupField = form.querySelector('#studentGroupField');

    modalElement.addEventListener('show.bs.modal', event => {

        const trigger = event.relatedTarget;

        // Opened by the server after a failed save: keep what the server rendered.
        if (!trigger) {
            return;
        }

        form.querySelectorAll('.is-invalid').forEach(field => field.classList.remove('is-invalid'));

        const studentId = trigger.dataset.editStudentId;

        if (studentId) {
            title.textContent = modalElement.dataset.editTitle;
            form.action = modalElement.dataset.studentsUrl + '/' + studentId;
            firstNameInput.value = trigger.dataset.editStudentFirstName;
            lastNameInput.value = trigger.dataset.editStudentLastName;
            emailInput.value = trigger.dataset.editStudentEmail;
            groupField.hidden = true;
        } else {
            title.textContent = modalElement.dataset.createTitle;
            form.action = modalElement.dataset.studentsUrl;
            firstNameInput.value = '';
            lastNameInput.value = '';
            emailInput.value = '';
            groupSelect.value = '';
            groupField.hidden = false;
        }

    });

    if (modalElement.dataset.open === 'true') {
        bootstrap.Modal.getOrCreateInstance(modalElement).show();
    }

}
