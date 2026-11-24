/*
 * The modal windows of the page of groups (templates/groups/list.html).
 *
 * 1. The window of the group form (#groupModal): one window for creating and editing.
 *    - Opened by the "Create" button: the form is empty and posts to /groups (create).
 *    - Opened by the edit button of a row: the form gets the values of the row (data-group-* attributes) and posts
 *      to /groups/{id} (update).
 *    - Opened by the server (data-open="true") after a failed save: the form already has the typed values and the
 *      errors, so the script does not touch it.
 * 2. The window that asks for the confirmation of deleting (#groupDeleteModal), only for ADMIN and OWNER: it gets
 *    the name of the group and the address /groups/{id}/delete from the delete button of the row.
 *
 * A window that the page does not have (the role has no right to it) is skipped.
 */
document.addEventListener('DOMContentLoaded', () => {
    setUpFormModal(document.getElementById('groupModal'));
    setUpDeleteModal(document.getElementById('groupDeleteModal'));
});

function setUpFormModal(modalElement) {

    if (modalElement === null) {
        return;
    }

    const form = modalElement.querySelector('form');
    const title = modalElement.querySelector('.modal-title');
    const nameInput = form.querySelector('#name');
    const facultySelect = form.querySelector('#facultyId');

    modalElement.addEventListener('show.bs.modal', event => {

        const trigger = event.relatedTarget;

        // Opened by the server after a failed save: keep what the server rendered.
        if (!trigger) {
            return;
        }

        form.querySelectorAll('.is-invalid').forEach(field => field.classList.remove('is-invalid'));

        const groupId = trigger.dataset.groupId;

        if (groupId) {
            title.textContent = modalElement.dataset.editTitle;
            form.action = modalElement.dataset.groupsUrl + '/' + groupId;
            nameInput.value = trigger.dataset.groupName;
            facultySelect.value = trigger.dataset.groupFacultyId;
        } else {
            title.textContent = modalElement.dataset.createTitle;
            form.action = modalElement.dataset.groupsUrl;
            nameInput.value = '';
            facultySelect.value = '';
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
    const groupName = modalElement.querySelector('#groupDeleteName');

    modalElement.addEventListener('show.bs.modal', event => {

        const trigger = event.relatedTarget;

        groupName.textContent = trigger.dataset.deleteGroupName;
        form.action = modalElement.dataset.groupsUrl + '/' + trigger.dataset.deleteGroupId + '/delete';

    });

}
