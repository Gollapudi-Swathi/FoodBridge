
const GET_DONORS_URL =
    "http://localhost:8080/AdminService/manageDonors";

const UPDATE_DONOR_URL =
    "http://localhost:8080/AdminService/updateDonorStatus";

const donorSearch = document.getElementById("donorSearch");
const donorStatusFilter = document.getElementById("donorStatusFilter");

const donorTableBody = document.getElementById("donorTableBody");

const totalDonors = document.getElementById("totalDonors");
const activeDonors = document.getElementById("activeDonors");
const inactiveDonors = document.getElementById("inactiveDonors");

const loadingMessage = document.getElementById("loadingMessage");
const errorMessage = document.getElementById("errorMessage");
const noDonors = document.getElementById("noDonors");

let donors = [];


// Get admin token
function getAdminToken() {

    return sessionStorage.getItem("adminToken");

}


// Escape HTML before displaying server data
function escapeHTML(value) {

    return String(value ?? "").replace(/[&<>"']/g, function(char) {

        const entities = {
            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#39;"
        };

        return entities[char];

    });

}


// Format registered date
function formatDate(dateValue) {

    if (!dateValue || dateValue === "null") {
        return "-";
    }

    const date = new Date(dateValue);

    if (isNaN(date.getTime())) {
        return "-";
    }

    return date.toLocaleDateString("en-IN");

}


// Load donors from AdminService
async function loadDonors() {

    const token = getAdminToken();

    if (!token) {

        loadingMessage.style.display = "none";

        errorMessage.innerText =
            "Admin session not found. Please log in again.";

        errorMessage.style.display = "block";

        return;
    }

    loadingMessage.style.display = "block";
    errorMessage.style.display = "none";

    try {

        const response = await fetch(GET_DONORS_URL, {

            method: "GET",

            headers: {
                "Authorization": "Bearer " + token
            }

        });

        const data = await response.json();

        if (response.status === 401 || response.status === 403) {

            throw new Error(
                data.message || "Admin authentication failed."
            );

        }

        if (!response.ok || data.status !== "success") {

            throw new Error(
                data.message || "Unable to load donors."
            );

        }

        donors = Array.isArray(data.donors) ? data.donors : [];

        updateStatistics();

        displayDonors();

    } catch (error) {

        console.error("Donor loading error:", error);

        errorMessage.innerText = error.message;

        errorMessage.style.display = "block";

    } finally {

        loadingMessage.style.display = "none";

    }

}


// Update donor statistics
function updateStatistics() {

    let active = 0;
    let inactive = 0;

    donors.forEach(function(donor) {

        const status = String(donor.accountStatus || "").toUpperCase();

        if (status === "ACTIVE") {
            active++;
        } else if (status === "INACTIVE") {
            inactive++;
        }

    });

    totalDonors.innerText = donors.length;

    activeDonors.innerText = active;

    inactiveDonors.innerText = inactive;

}


// Display donor records
function displayDonors() {

    donorTableBody.innerHTML = "";

    const searchValue = donorSearch.value.trim().toLowerCase();

    const selectedStatus = donorStatusFilter.value.toUpperCase();

    const filteredDonors = donors.filter(function(donor) {

        const name = String(donor.fullName || "").toLowerCase();
        const email = String(donor.email || "").toLowerCase();
        const phone = String(donor.phone || "").toLowerCase();

        const status = String(donor.accountStatus || "").toUpperCase();

        const matchesSearch =
            name.includes(searchValue) ||
            email.includes(searchValue) ||
            phone.includes(searchValue);

        const matchesStatus =
            selectedStatus === "ALL" ||
            status === selectedStatus;

        return matchesSearch && matchesStatus;

    });


    filteredDonors.forEach(function(donor) {

        const status = String(
            donor.accountStatus || "INACTIVE"
        ).toUpperCase();

        const isActive = status === "ACTIVE";

        const row = document.createElement("tr");

        row.innerHTML = `

            <td>#D${escapeHTML(donor.userId)}</td>

            <td>${escapeHTML(donor.fullName)}</td>

            <td>${escapeHTML(donor.email)}</td>

            <td>${escapeHTML(donor.phone)}</td>

            <td>${escapeHTML(formatDate(donor.createdAt))}</td>

            <td>
                <span class="status ${isActive ? "active" : "inactive"}">
                    ${escapeHTML(status)}
                </span>
            </td>

            <td>
                <button
                    class="donor-status-btn ${isActive ? "deactivate-btn" : "activate-btn"}"
                    data-user-id="${escapeHTML(donor.userId)}"
                    data-status="${isActive ? "INACTIVE" : "ACTIVE"}">

                    ${isActive ? "Deactivate" : "Activate"}

                </button>
            </td>

        `;

        donorTableBody.appendChild(row);

    });


    noDonors.style.display =
        filteredDonors.length === 0 ? "block" : "none";

}


// Activate or deactivate donor
async function updateDonorStatus(userId, newStatus) {

    const token = getAdminToken();

    const message = newStatus === "INACTIVE"
        ? "Are you sure you want to deactivate this donor?"
        : "Do you want to activate this donor?";

    if (!confirm(message)) {
        return;
    }

    try {

        const response = await fetch(UPDATE_DONOR_URL, {

            method: "POST",

            headers: {
                "Content-Type": "application/json",
                "Authorization": "Bearer " + token
            },

            body: JSON.stringify({

                userId: Number(userId),

                status: newStatus

            })

        });

        const data = await response.json();

        if (response.status === 401 || response.status === 403) {

            throw new Error(
                data.message || "Admin authentication failed."
            );

        }

        if (!response.ok || data.status !== "success") {

            throw new Error(
                data.message || "Unable to update donor status."
            );

        }

        alert(data.message || "Donor status updated successfully.");

        // Reload actual database records
        await loadDonors();

    } catch (error) {

        console.error("Donor status update error:", error);

        alert(error.message);

    }

}


// Handle Activate / Deactivate button clicks
donorTableBody.addEventListener("click", function(event) {

    const button = event.target.closest(".donor-status-btn");

    if (!button) {
        return;
    }

    const userId = button.dataset.userId;

    const newStatus = button.dataset.status;

    updateDonorStatus(userId, newStatus);

});


// Search donors
donorSearch.addEventListener("input", function() {

    displayDonors();

});


// Filter donors by status
donorStatusFilter.addEventListener("change", function() {

    displayDonors();

});


// Logout
document.getElementById("logoutLink").addEventListener("click", function() {

    sessionStorage.removeItem("adminToken");
    sessionStorage.removeItem("adminName");
    sessionStorage.removeItem("adminEmail");

});


// Load donors when page opens
loadDonors();
