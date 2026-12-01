/*
 * The windows of the list of lessons (templates/lessons/list.html): #lessonModal for creating and editing, and
 * #lessonCancelModal for the confirmation of cancelling.
 *
 * - Opened by the "Create" button: the form is emptied, also after an earlier failed save, the date is the date of the
 *   filter, and the form posts to /lessons.
 * - Opened by the edit button of a row: the form gets the data of the row (data-edit-lesson-* attributes) and posts to
 *   /lessons/{id}.
 * - Opened by the server (data-open="true") after a failed save: the form already has the typed values, the errors and
 *   the busy lessons, so the script does not touch it.
 */
document.addEventListener('DOMContentLoaded', () => {
    setUpFormModal(document.getElementById('lessonModal'));
    setUpCancelModal(document.getElementById('lessonCancelModal'));
});

function setUpCancelModal(modalElement) {

    if (modalElement === null) {
        return;
    }

    const form = modalElement.querySelector('form');
    const lessonName = modalElement.querySelector('#lessonCancelName');

    modalElement.addEventListener('show.bs.modal', event => {

        const trigger = event.relatedTarget;

        lessonName.textContent = trigger.dataset.cancelLessonName;
        form.action = modalElement.dataset.lessonsUrl + '/' + trigger.dataset.cancelLessonId + '/cancel';

    });

}

function setUpFormModal(modalElement) {

    if (modalElement === null) {
        return;
    }

    const form = modalElement.querySelector('form');
    const title = modalElement.querySelector('.modal-title');
    const subjectSelect = form.querySelector('#subjectId');
    const teacherSelect = form.querySelector('#teacherId');
    const roomSelect = form.querySelector('#roomId');
    const timeSlotSelect = form.querySelector('#timeSlotId');
    const dateInput = form.querySelector('#date');
    const typeSelect = form.querySelector('#type');
    const groupCheckboxes = form.querySelectorAll('input[type="checkbox"][name="groupIds"]');

    modalElement.addEventListener('show.bs.modal', event => {

        const trigger = event.relatedTarget;

        // Opened by the server after a failed save: keep what the server rendered.
        if (!trigger) {
            return;
        }

        form.querySelectorAll('.is-invalid').forEach(field => field.classList.remove('is-invalid'));

        const conflicts = form.querySelector('.lesson-conflicts');

        if (conflicts !== null) {
            conflicts.remove();
        }

        const lessonId = trigger.dataset.editLessonId;

        if (lessonId) {
            title.textContent = modalElement.dataset.editTitle;
            form.action = modalElement.dataset.lessonsUrl + '/' + lessonId;
            subjectSelect.value = trigger.dataset.editLessonSubjectId;
            teacherSelect.value = trigger.dataset.editLessonTeacherId;
            roomSelect.value = trigger.dataset.editLessonRoomId;
            timeSlotSelect.value = trigger.dataset.editLessonTimeSlotId;
            dateInput.value = trigger.dataset.editLessonDate;
            typeSelect.value = trigger.dataset.editLessonType;

            const groupIds = trigger.dataset.editLessonGroupIds.split(',');
            groupCheckboxes.forEach(checkbox => checkbox.checked = groupIds.includes(checkbox.value));
        } else {
            title.textContent = modalElement.dataset.createTitle;
            form.action = modalElement.dataset.lessonsUrl;
            subjectSelect.value = '';
            teacherSelect.value = '';
            roomSelect.value = '';
            timeSlotSelect.value = '';
            dateInput.value = modalElement.dataset.defaultDate;
            typeSelect.value = '';
            groupCheckboxes.forEach(checkbox => checkbox.checked = false);
        }

    });

    if (modalElement.dataset.open === 'true') {
        bootstrap.Modal.getOrCreateInstance(modalElement).show();
    }

}
