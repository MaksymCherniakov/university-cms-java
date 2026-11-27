/*
 * The window "group of the student" of the list of students (templates/students/list.html).
 *
 * It is opened by the button of a row and gets the data of the student from its data-student-* attributes:
 * - the assign form posts to /students/{id}/group; the current group is chosen in the list;
 * - the remove form posts to /students/{id}/group/remove with the current group; it is hidden for a student without
 *   a group.
 *
 * The page has no window when the role has no right to assign students; then the script does nothing.
 */
document.addEventListener('DOMContentLoaded', () => {
    setUpGroupModal(document.getElementById('studentGroupModal'));
});

function setUpGroupModal(modalElement) {

    if (modalElement === null) {
        return;
    }

    const assignForm = modalElement.querySelector('#studentGroupAssignForm');
    const removeForm = modalElement.querySelector('#studentGroupRemoveForm');
    const groupSelect = assignForm.querySelector('#studentGroupId');
    const currentGroupInput = removeForm.querySelector('input[name="groupId"]');
    const studentName = modalElement.querySelector('#studentGroupStudentName');
    const currentGroup = modalElement.querySelector('#studentGroupCurrent');

    modalElement.addEventListener('show.bs.modal', event => {

        const trigger = event.relatedTarget;
        const groupUrl = modalElement.dataset.studentsUrl + '/' + trigger.dataset.studentId + '/group';
        const groupId = trigger.dataset.studentGroupId;

        studentName.textContent = trigger.dataset.studentName;
        assignForm.action = groupUrl;
        removeForm.action = groupUrl + '/remove';

        if (groupId) {
            currentGroup.textContent = trigger.dataset.studentGroupName;
            groupSelect.value = groupId;
            currentGroupInput.value = groupId;
            removeForm.hidden = false;
        } else {
            currentGroup.textContent = modalElement.dataset.noGroupText;
            groupSelect.value = '';
            currentGroupInput.value = '';
            removeForm.hidden = true;
        }

    });

}
