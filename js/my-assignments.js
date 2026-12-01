
const API_URL =
    "http://localhost:8080/AssignmentService/volunteerAssignments";

const PROFILE_URL =
    "http://localhost:8080/VolunteerService/volunteerProfile";

const token = sessionStorage.getItem("token");

const tableBody =
    document.getElementById("assignmentTableBody");

const searchInput =
    document.getElementById("searchAssignment");

const statusFilter =
    document.getElementById("statusFilter");

let allAssignments = [];


// Load volunteer profile
async function loadVolunteerProfile() {

    try {

        const response = await fetch(PROFILE_URL, {
            headers: {
                "Authorization": "Bearer " + token
            }
        });

        const data = await response.json();

        if (response.ok && data.status === "success") {

            const name = data.fullName || "Volunteer";

            document.getElementById("volunteerName").textContent = name;

            document.getElementById("volunteerInitials").textContent =
                name.charAt(0).toUpperCase();
        }

    } catch (error) {

        console.error("Profile error:", error);
    }
}


// Load assignments
async function loadAssignments() {

    if (!token) {

        tableBody.innerHTML =
            '<tr><td colspan="7">Please login again.</td></tr>';

        return;
    }

    try {

        const response = await fetch(API_URL, {
            method: "GET",
            headers: {
                "Authorization": "Bearer " + token
            }
        });

        const data = await response.json();

        if (!response.ok || data.status !== "success") {

            throw new Error(data.message || "Unable to load assignments");
        }

        allAssignments = data.assignments || [];

        updateStatistics();

        displayAssignments(allAssignments);

    } catch (error) {

        console.error("Assignment error:", error);

        tableBody.innerHTML =
            '<tr><td colspan="7">Unable to load assignments.</td></tr>';
    }
}


// Update statistics
function updateStatistics() {

    const total = allAssignments.length;

    const pending = allAssignments.filter(a =>
        a.pickupStatus === "ASSIGNED"
    ).length;

    const pickedUp = allAssignments.filter(a =>
        a.pickupStatus === "PICKED_UP"
    ).length;

  const completed = allAssignments.filter(
    a => a.distributionStatus === "DISTRIBUTED" ||
         a.distributionStatus === "COMPLETED"
).length;

    document.getElementById("totalCount").textContent = total;

    document.getElementById("pendingCount").textContent = pending;

    document.getElementById("pickupCount").textContent = pickedUp;

    document.getElementById("completedCount").textContent = completed;
}


// Get readable status
function getStatus(assignment) {

    if (assignment.distributionStatus === "COMPLETED") {
        return "COMPLETED";
    }

    if (assignment.distributionStatus === "DISTRIBUTED") {
        return "DISTRIBUTED";
    }

    if (assignment.pickupStatus === "PICKED_UP") {
        return "PICKED_UP";
    }

    return "ASSIGNED";
}


// Display assignments
function displayAssignments(assignments) {

    tableBody.innerHTML = "";

    document.getElementById("noAssignments").style.display =
        assignments.length === 0 ? "block" : "none";

    if (assignments.length === 0) {
        return;
    }

    assignments.forEach(assignment => {

        const row = document.createElement("tr");

        const status = getStatus(assignment);

        const date = assignment.pickupDate
            ? new Date(assignment.pickupDate + "T00:00:00")
                .toLocaleDateString("en-GB")
            : "—";

        const time = assignment.pickupTime
            ? assignment.pickupTime.substring(0, 5)
            : "—";

        const statusClass = {
            ASSIGNED: "assigned",
            PICKED_UP: "picked-up",
            DISTRIBUTED: "accepted",
            COMPLETED: "completed"
        }[status];

        row.innerHTML = `
            <td>#${assignment.assignmentId}</td>
            <td>#${assignment.donationId}</td>
            <td>${date}</td>
            <td>${escapeHTML(time)}</td>
            <td>${escapeHTML(assignment.pickupAddress || "—")}</td>
            <td>
                <span class="status ${statusClass}">
                    ${formatStatus(status)}
                </span>
            </td>
            <td>
                <a
                    href="task-details.html?assignmentId=${encodeURIComponent(assignment.assignmentId)}"
                    class="view-link">
                    View
                </a>
            </td>
        `;

        tableBody.appendChild(row);
    });
}


// Search and filter
function filterAssignments() {

    const searchValue =
        searchInput.value.trim().toLowerCase();

    const selectedStatus = statusFilter.value;

    const filtered = allAssignments.filter(assignment => {

        const status = getStatus(assignment);

        const matchesSearch =
            String(assignment.assignmentId).includes(searchValue) ||
            String(assignment.donationId).includes(searchValue) ||
            String(assignment.pickupAddress || "")
                .toLowerCase().includes(searchValue);

        const matchesStatus =
            selectedStatus === "all" ||
            status === selectedStatus;

        return matchesSearch && matchesStatus;
    });

    displayAssignments(filtered);
}


// Format status
function formatStatus(status) {

    return status
        .replace("_", " ")
        .toLowerCase()
        .replace(/\b\w/g, letter => letter.toUpperCase());
}


// Escape HTML
function escapeHTML(value) {

    return String(value)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#039;");
}


// Search events
searchInput.addEventListener("input", filterAssignments);

statusFilter.addEventListener("change", filterAssignments);


// Start
loadVolunteerProfile();
loadAssignments();
