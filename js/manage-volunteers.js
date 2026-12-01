
const volunteerSearch = document.getElementById("volunteerSearch");
const accountFilter = document.getElementById("accountFilter");

const volunteerTableBody = document.getElementById("volunteerTableBody");
const noVolunteers = document.getElementById("noVolunteers");

const totalVolunteers = document.getElementById("totalVolunteers");
const activeVolunteers = document.getElementById("activeVolunteers");
const inactiveVolunteers = document.getElementById("inactiveVolunteers");

const API_URL = "http://localhost:8080/AdminService/manageVolunteers";

const adminToken = sessionStorage.getItem("adminToken");

let volunteers = [];

// Check admin authentication
if (!adminToken) {
    alert("Admin session expired. Please login again.");
    window.location.href = "login.html";
}

// Load volunteers from backend
async function loadVolunteers() {

    volunteerTableBody.innerHTML = `
        <tr>
            <td colspan="7">Loading volunteers...</td>
        </tr>
    `;

    try {

        const response = await fetch(API_URL, {
            method: "GET",
            headers: {
                "Authorization": "Bearer " + adminToken
            }
        });

        const data = await response.json();

        if (!response.ok || data.status !== "success") {
            throw new Error(data.message || "Unable to load volunteers.");
        }

        volunteers = data.volunteers || [];

        updateVolunteerStatistics();
        displayVolunteers();

    } catch (error) {

        console.error("Volunteer loading error:", error);

        volunteerTableBody.innerHTML = `
            <tr>
                <td colspan="7">Unable to load volunteers.</td>
            </tr>
        `;

    }
}

// Display volunteer records dynamically
function displayVolunteers() {

    const searchValue = volunteerSearch.value.trim().toLowerCase();
    const accountValue = accountFilter.value;

    const filteredVolunteers = volunteers.filter(volunteer => {

        const name = (volunteer.fullName || "").toLowerCase();
        const email = (volunteer.email || "").toLowerCase();
        const phone = (volunteer.phone || "").toLowerCase();
        const status = (volunteer.accountStatus || "").toUpperCase();

        const matchesSearch =
            name.includes(searchValue) ||
            email.includes(searchValue) ||
            phone.includes(searchValue);

        const matchesAccount =
            accountValue === "all" ||
            status === accountValue;

        return matchesSearch && matchesAccount;
    });

    volunteerTableBody.innerHTML = "";

    if (filteredVolunteers.length === 0) {

        noVolunteers.style.display = "block";
        return;

    }

    noVolunteers.style.display = "none";

    filteredVolunteers.forEach(volunteer => {

        const status = (volunteer.accountStatus || "INACTIVE").toUpperCase();
        const isActive = status === "ACTIVE";

        const row = document.createElement("tr");

        row.dataset.userId = volunteer.userId;

        const values = [
            volunteer.userId,
            volunteer.fullName,
            volunteer.email,
            volunteer.phone,
            formatDate(volunteer.createdAt)
        ];

        values.forEach(value => {

            const cell = document.createElement("td");
            cell.textContent = value ?? "N/A";
            row.appendChild(cell);

        });

        // Account status
        const statusCell = document.createElement("td");
        const statusBadge = document.createElement("span");

        statusBadge.className = isActive
            ? "status active"
            : "status inactive";

        statusBadge.textContent = isActive ? "Active" : "Inactive";

        statusCell.appendChild(statusBadge);
        row.appendChild(statusCell);

        // Actions
        const actionCell = document.createElement("td");

        const viewButton = document.createElement("button");
        viewButton.className = "volunteer-view-btn";
        viewButton.textContent = "View";

        const statusButton = document.createElement("button");

        statusButton.className = isActive
            ? "volunteer-status-btn deactivate-btn"
            : "volunteer-status-btn activate-btn";

        statusButton.textContent = isActive ? "Deactivate" : "Activate";

        actionCell.appendChild(viewButton);
        actionCell.appendChild(statusButton);

        row.appendChild(actionCell);

        volunteerTableBody.appendChild(row);

    });

}

// Format registration date
function formatDate(dateValue) {

    if (!dateValue) {
        return "N/A";
    }

    const date = new Date(dateValue);

    if (isNaN(date.getTime())) {
        return "N/A";
    }

    return date.toLocaleDateString("en-IN");

}

// Update volunteer statistics
function updateVolunteerStatistics() {

    const activeCount = volunteers.filter(
        volunteer => volunteer.accountStatus === "ACTIVE"
    ).length;

    const inactiveCount = volunteers.filter(
        volunteer => volunteer.accountStatus === "INACTIVE"
    ).length;

    totalVolunteers.textContent = volunteers.length;
    activeVolunteers.textContent = activeCount;
    inactiveVolunteers.textContent = inactiveCount;

}

// Search and filter events
volunteerSearch.addEventListener("input", displayVolunteers);
accountFilter.addEventListener("change", displayVolunteers);

// Handle View button
volunteerTableBody.addEventListener("click", function(event) {

    const row = event.target.closest("tr");

    if (!row) {
        return;
    }

    const userId = Number(row.dataset.userId);

    const volunteer = volunteers.find(
        item => Number(item.userId) === userId
    );

    if (!volunteer) {
        return;
    }

    // View volunteer details
    if (event.target.classList.contains("volunteer-view-btn")) {

        alert(
            "Volunteer Details\n\n" +
            "Volunteer ID: " + volunteer.userId + "\n" +
            "Name: " + volunteer.fullName + "\n" +
            "Email: " + volunteer.email + "\n" +
            "Phone: " + volunteer.phone + "\n" +
            "Account Status: " + volunteer.accountStatus + "\n" +
            "Registered Date: " + formatDate(volunteer.createdAt)
        );

    }

    // Activate / Deactivate
    if (event.target.classList.contains("volunteer-status-btn")) {

        alert("Volunteer status update will be connected to the backend in the next step.");

    }

});

// Logout
document.getElementById("logoutLink").addEventListener("click", function() {

    sessionStorage.removeItem("adminToken");
    sessionStorage.removeItem("adminId");
    sessionStorage.removeItem("adminName");
    sessionStorage.removeItem("adminEmail");

});

// Display admin name
document.getElementById("adminName").textContent =
    sessionStorage.getItem("adminName") || "Administrator";

// Initial loading
loadVolunteers();
