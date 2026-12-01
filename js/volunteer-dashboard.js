
const availabilityToggle =
    document.getElementById("availabilityToggle");

const availabilityText =
    document.getElementById("availabilityText");

const assignmentsTableBody =
    document.getElementById("assignmentsTableBody");

const assignedTasksCount =
    document.getElementById("assignedTasksCount");

const upcomingPickupsCount =
    document.getElementById("upcomingPickupsCount");

const completedTasksCount =
    document.getElementById("completedTasksCount");

const token = sessionStorage.getItem("token");

const ASSIGNMENT_API =
    "http://localhost:8080/AssignmentService/volunteerAssignments";

const PROFILE_API =
    "http://localhost:8080/VolunteerService/volunteerProfile";


// Load volunteer profile
async function loadVolunteerProfile() {

    try {

        const response = await fetch(PROFILE_API, {
            method: "GET",
            headers: {
                "Authorization": "Bearer " + token
            }
        });

        const data = await response.json();

        if (response.ok && data.status === "success") {

            const name = data.fullName || "Volunteer";

            document.getElementById("volunteerName").textContent = name;

            document.getElementById("welcomeName").textContent =
                "Hello, " + name + "! 👋";

            if (data.availabilityStatus) {

                const available =
                    data.availabilityStatus === "AVAILABLE";

                availabilityToggle.checked = available;
                updateAvailabilityText(available);
            }
        }

    } catch (error) {

        console.error("Profile loading error:", error);
    }
}


// Load volunteer assignments
async function loadAssignments() {

    try {

        if (!token) {
            assignmentsTableBody.innerHTML =
                '<tr><td colspan="7">Please login again.</td></tr>';
            return;
        }

        const response = await fetch(ASSIGNMENT_API, {
            method: "GET",
            headers: {
                "Authorization": "Bearer " + token
            }
        });

        const data = await response.json();

        if (!response.ok || data.status !== "success") {
            throw new Error(data.message || "Unable to load assignments");
        }

        const assignments = data.assignments || [];

        // Update dashboard statistics
        assignedTasksCount.textContent = assignments.length;

        const upcoming = assignments.filter(a =>
            a.pickupStatus === "ASSIGNED"
        ).length;

        const completed = assignments.filter(a =>
            a.distributionStatus === "COMPLETED"
        ).length;

        upcomingPickupsCount.textContent = upcoming;
        completedTasksCount.textContent = completed;

        // Display assignment rows
        if (assignments.length === 0) {

            assignmentsTableBody.innerHTML =
                '<tr><td colspan="7">No assignments available.</td></tr>';

            return;
        }

        assignmentsTableBody.innerHTML = "";

        assignments.forEach(assignment => {

            const row = document.createElement("tr");

            const status =
                assignment.distributionStatus === "COMPLETED"
                    ? "Completed"
                    : assignment.distributionStatus === "DISTRIBUTED"
                    ? "Distributed"
                    : assignment.pickupStatus === "PICKED_UP"
                    ? "Picked Up"
                    : "Assigned";

            const date = assignment.pickupDate
                ? new Date(assignment.pickupDate + "T00:00:00")
                    .toLocaleDateString("en-GB")
                : "—";

            const time = assignment.pickupTime
                ? assignment.pickupTime.substring(0, 5)
                : "—";

            row.innerHTML = `
                <td>#${assignment.assignmentId}</td>
                <td>#${assignment.donationId}</td>
                <td>${date}</td>
                <td>${time}</td>
                <td>${escapeHTML(assignment.pickupAddress || "—")}</td>
                <td>
                    <span class="status pending">
                        ${status}
                    </span>
                </td>
                <td>
                    <a href="my-assignments.html" class="view-link">
                        View
                    </a>
                </td>
            `;

            assignmentsTableBody.appendChild(row);
        });

    } catch (error) {

        console.error("Assignment loading error:", error);

        assignmentsTableBody.innerHTML =
            '<tr><td colspan="7">Unable to load assignments. Please try again.</td></tr>';
    }
}


// Prevent HTML injection in text values
function escapeHTML(value) {

    return String(value)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#039;");
}


// Update availability label
function updateAvailabilityText(available) {

    if (available) {

        availabilityText.textContent = "Available";
        availabilityText.style.color = "#287747";

    } else {

        availabilityText.textContent = "Unavailable";
        availabilityText.style.color = "#b04a43";
    }
}


// Availability toggle (visual only for now)
availabilityToggle.addEventListener("change", function() {

    updateAvailabilityText(availabilityToggle.checked);

});


// Start dashboard
if (token) {

    loadVolunteerProfile();
    loadAssignments();

} else {

    assignmentsTableBody.innerHTML =
        '<tr><td colspan="7">Please login again.</td></tr>';
}
