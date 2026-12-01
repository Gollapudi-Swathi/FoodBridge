
// ============================================
// FOODBRIDGE - MY DONATIONS
// ============================================

const baseURL = "http://localhost:8080/DonationService";

const statusFilter = document.getElementById("statusFilter");
const donationRecords = document.getElementById("donationRecords");

const emptyMessage = document.getElementById("emptyMessage");
const loadingMessage = document.getElementById("loadingMessage");
const errorMessage = document.getElementById("errorMessage");

const totalDonations = document.getElementById("totalDonations");
const pendingDonations = document.getElementById("pendingDonations");
const acceptedDonations = document.getElementById("acceptedDonations");
const completedDonations = document.getElementById("completedDonations");

let donations = [];


// ============================================
// 1. LOAD DONATIONS WHEN PAGE OPENS
// ============================================

document.addEventListener("DOMContentLoaded", function () {

    const token = sessionStorage.getItem("token");
    const role = sessionStorage.getItem("role");

    // Check login
    if (!token || role !== "DONOR") {

        window.location.href = "../login.html";
        return;

    }

    // Status filter
    if (statusFilter) {

        statusFilter.addEventListener("change", function () {

            displayDonations();

        });

    }

    // Logout
    const logoutButton = document.getElementById("logoutButton");

    if (logoutButton) {

        logoutButton.addEventListener("click", function (event) {

            event.preventDefault();

            sessionStorage.clear();

            window.location.href = "../login.html";

        });

    }

    // Load donation records
    loadDonations();

});


// ============================================
// 2. FETCH DONATIONS FROM DONATIONSERVICE
// ============================================

async function loadDonations() {

    const token = sessionStorage.getItem("token");

    loadingMessage.hidden = false;
    errorMessage.hidden = true;
    emptyMessage.hidden = true;

    try {

        const response = await fetch(
            `${baseURL}/viewDonations`,
            {
                method: "GET",

                headers: {
                    "Authorization": "Bearer " + token
                }
            }
        );

        if (response.status === 401) {

            sessionStorage.clear();

            window.location.href = "../login.html";

            throw new Error("Session expired. Please login again.");

        }

        if (response.status === 403) {

            throw new Error(
                "You are not authorized to view these donations."
            );

        }

        if (!response.ok) {

            throw new Error("Unable to fetch donation records.");

        }

        const data = await response.json();

        if (!Array.isArray(data)) {

            throw new Error("Invalid donation data received.");

        }

        donations = data;

        displaySummary();

        displayDonations();

    } catch (error) {

        console.error("Donation loading error:", error);

        errorMessage.textContent = error.message;
        errorMessage.hidden = false;

    } finally {

        loadingMessage.hidden = true;

    }

}


// ============================================
// 3. DISPLAY SUMMARY CARD COUNTS
// ============================================

function displaySummary() {

    totalDonations.textContent = donations.length;

    pendingDonations.textContent =
        donations.filter(function (donation) {

            return donation.status === "PENDING";

        }).length;


    acceptedDonations.textContent =
        donations.filter(function (donation) {

            return donation.status === "ACCEPTED";

        }).length;


    completedDonations.textContent =
        donations.filter(function (donation) {

            return donation.status === "COMPLETED";

        }).length;

}


// ============================================
// 4. DISPLAY DONATION RECORDS
// ============================================

function displayDonations() {

    const selectedStatus = statusFilter.value;

    donationRecords.innerHTML = "";

    const filteredDonations = donations.filter(function (donation) {

        return selectedStatus === "all" ||
               donation.status === selectedStatus;

    });


    // No donation records
    if (filteredDonations.length === 0) {

        emptyMessage.hidden = false;

        return;

    }

    emptyMessage.hidden = true;


    // Create table rows
    filteredDonations.forEach(function (donation) {

        const row = document.createElement("tr");

        const statusClass = String(donation.status || "")
            .toLowerCase()
            .replace(/_/g, "-");


        // Donation ID
        const idCell = document.createElement("td");

        idCell.textContent = "#" + donation.donationId;


        // Food name
        const foodCell = document.createElement("td");

        foodCell.textContent = donation.foodName || "--";


        // Quantity
        const quantityCell = document.createElement("td");

        quantityCell.textContent =
            `${donation.quantity ?? "--"} ${donation.unit || ""}`.trim();


        // Submitted date
        const dateCell = document.createElement("td");

        dateCell.textContent = formatDate(donation.submittedDate);


        // NGO name
        const ngoCell = document.createElement("td");

        ngoCell.textContent = donation.ngoName || "Not Assigned";


        // Status
        const statusCell = document.createElement("td");

        const statusBadge = document.createElement("span");

        statusBadge.className = "status " + statusClass;

        statusBadge.textContent = donation.status || "--";

        statusCell.appendChild(statusBadge);


        // Actions
        const actionCell = document.createElement("td");


        // View Details button
        const viewButton = document.createElement("a");

        viewButton.href =
            `donation-details.html?donationId=${encodeURIComponent(donation.donationId)}`;

        viewButton.className = "view-link";

        viewButton.textContent = "View";

        actionCell.appendChild(viewButton);


        // Edit button only for PENDING donations
        if (donation.status === "PENDING") {

            const editButton = document.createElement("a");

            editButton.href =
                `edit-donation.html?donationId=${encodeURIComponent(donation.donationId)}`;

            editButton.className = "edit-btn";

            editButton.textContent = "Edit";

            actionCell.appendChild(document.createTextNode(" "));

            actionCell.appendChild(editButton);

        }


        // Add all cells to row
        row.appendChild(idCell);
        row.appendChild(foodCell);
        row.appendChild(quantityCell);
        row.appendChild(dateCell);
        row.appendChild(ngoCell);
        row.appendChild(statusCell);
        row.appendChild(actionCell);

        donationRecords.appendChild(row);

    });

}


// ============================================
// 5. FORMAT SUBMITTED DATE
// ============================================

function formatDate(value) {

    if (!value) {

        return "--";

    }

    const date = new Date(String(value).replace(" ", "T"));

    if (isNaN(date.getTime())) {

        return value;

    }

    return date.toLocaleDateString("en-IN", {

        day: "2-digit",
        month: "short",
        year: "numeric"

    });

}


// ============================================
// 6. ESCAPE HTML
// ============================================

function escapeHTML(value) {

    return String(value ?? "").replace(/[&<>"']/g, function (character) {

        const entities = {

            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#39;"

        };

        return entities[character];

    });

}
