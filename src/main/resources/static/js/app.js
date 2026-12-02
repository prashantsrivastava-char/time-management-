document.addEventListener("DOMContentLoaded", function () {
    // Mobile sidebar toggle
    const toggleBtn = document.getElementById("sidebarToggleBtn");
    const sidebar = document.getElementById("appSidebar");
    if (toggleBtn && sidebar) {
        toggleBtn.addEventListener("click", function () {
            sidebar.classList.toggle("show");
        });
    }

    // Confirmation dialog for destructive / status-changing forms
    document.querySelectorAll("form[data-confirm]").forEach(function (form) {
        form.addEventListener("submit", function (event) {
            const msg = form.getAttribute("data-confirm");
            if (msg && !window.confirm(msg)) {
                event.preventDefault();
            }
        });
    });

    // Quick mark-all helper on faculty attendance screen
    document.querySelectorAll("[data-mark-all]").forEach(function (btn) {
        btn.addEventListener("click", function () {
            const status = btn.getAttribute("data-mark-all");
            document.querySelectorAll("select.attendance-status-select").forEach(function (sel) {
                sel.value = status;
            });
        });
    });

    // Client-side time-range guard & live conflict preview on timetable form
    const ttForm = document.getElementById("timetableEntryForm");
    if (ttForm) {
        ttForm.addEventListener("submit", function (event) {
            const start = ttForm.querySelector("[name='startTime']");
            const end = ttForm.querySelector("[name='endTime']");
            if (start && end && start.value && end.value && start.value >= end.value) {
                event.preventDefault();
                alert("Start time must be strictly earlier than end time.");
            }
        });

        const previewBtn = document.getElementById("previewConflictBtn");
        const alertBox = document.getElementById("conflictPreviewAlert");
        if (previewBtn && alertBox) {
            previewBtn.addEventListener("click", async function () {
                const formData = new FormData(ttForm);
                const csrfInput = ttForm.querySelector("input[name='_csrf']");
                const headers = {};
                if (csrfInput) {
                    headers["X-CSRF-TOKEN"] = csrfInput.value;
                }
                const params = new URLSearchParams();
                ["id", "facultyId", "classroomId", "cohortId", "dayOfWeek", "startTime", "endTime"].forEach(function (k) {
                    const v = formData.get(k);
                    if (v) params.append(k, v);
                });
                try {
                    const res = await fetch("/admin/timetable/check-conflict", {
                        method: "POST",
                        headers: Object.assign({"Content-Type": "application/x-www-form-urlencoded"}, headers),
                        body: params.toString()
                    });
                    const data = await res.json();
                    alertBox.classList.remove("d-none", "alert-success", "alert-danger");
                    if (data.valid) {
                        alertBox.classList.add("alert-success");
                        alertBox.textContent = "No scheduling conflicts found for the selected Faculty, Classroom, or Cohort.";
                    } else {
                        alertBox.classList.add("alert-danger");
                        alertBox.textContent = (data.conflicts || []).join("; ");
                    }
                } catch (err) {
                    alertBox.classList.remove("d-none", "alert-success");
                    alertBox.classList.add("alert-danger");
                    alertBox.textContent = "Unable to check conflicts right now.";
                }
            });
        }
    }
});
