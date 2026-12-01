
const API_URL = "http://localhost:8080/NGOService/viewDonations";

const token = sessionStorage.getItem("token");

const donationRecords = document.getElementById("donationRecords");

const totalCount = document.getElementById("totalCount");
const pendingCount = document.getElementById("pendingCount");
const acceptedCount = document.getElementById("acceptedCount");

const searchDonation = document.getElementById("searchDonation");
const foodTypeFilter = document.getElementById("foodTypeFilter");
const statusFilter = document.getElementById("statusFilter");

const loadingMessage = document.getElementById("loadingMessage");
const noDonations = document.getElementById("noDonations");
const errorMessage = document.getElementById("errorMessage");

let donations = [];

// Check login
if (!token) {
    alert("Please login first.");
    window.location.href = "../login.html";
}

// Load donations when page opens
document.addEventListener("DOMContentLoaded", function () {
    if (token) {
        loadDonations();
    }
});

// GET available donations
async function loadDonations() {

    loadingMessage.hidden = false;
    noDonations.hidden = true;
    errorMessage.hidden = true;

    try {

        const response = await fetch(API_URL, {
            method: "GET",
            headers: {
                "Authorization": "Bearer " + token
            }
        });

        const data = await response.json();

        if (!response.ok) {
            throw new Error(data.message || "Unable to load donations.");
        }

        donations = Array.isArray(data) ? data : [];

        updateSummary();
        displayDonations(donations);

    } catch (error) {

        console.error("Donation loading error:", error);

        errorMessage.hidden = false;
        errorMessage.textContent = error.message;

    } finally {

        loadingMessage.hidden = true;

    }
}


// Update summary cards
function updateSummary() {

    totalCount.textContent = donations.length;

    pendingCount.textContent = donations.filter(
        donation => donation.status === "PENDING"
    ).length;

    // Accepted-today count is not yet provided by the backend.
    acceptedCount.textContent = "0";
}


// Display donations in table
function displayDonations(list) {

    donationRecords.innerHTML = "";

    noDonations.hidden = list.length !== 0;

    list.forEach(donation => {

        const row = document.createElement("tr");

        const foodName = donation.foodName || "";
        const foodType = donation.foodType || "Not specified";
        const quantity = donation.quantity ?? "";
        const unit = donation.unit || "";
        const safeUntil = donation.safeUntil || "Not specified";
        const city = donation.city || "Not specified";
        const status = donation.status || "PENDING";

        row.dataset.food = foodType;
        row.dataset.status = status;

        const idCell = document.createElement("td");
        idCell.textContent = "#" + donation.donationId;

        const foodCell = document.createElement("td");

        const foodTitle = document.createElement("strong");
        foodTitle.textContent = foodName;

        const category = document.createElement("small");
        category.className = "food-category";
        category.textContent = foodType;

        foodCell.append(foodTitle, category);

        const quantityCell = document.createElement("td");
        quantityCell.textContent = quantity + " " + unit;

        const donorCell = document.createElement("td");
        donorCell.textContent = "Donor #" + donation.donorId;

        const safeCell = document.createElement("td");
        safeCell.textContent = safeUntil;

        const locationCell = document.createElement("td");
        locationCell.textContent = city;

        const statusCell = document.createElement("td");

        const statusLabel = document.createElement("span");
        statusLabel.className = "status " + status.toLowerCase();
        statusLabel.textContent = status;

        statusCell.appendChild(statusLabel);

        const actionCell = document.createElement("td");
        actionCell.className = "donation-actions";

        const detailsButton = document.createElement("button");
        detailsButton.className = "details-btn";
        detailsButton.textContent = "Details";

        detailsButton.addEventListener("click", function () {
            alert(
                "Food: " + foodName +
                "\nQuantity: " + quantity + " " + unit +
                "\nFood Type: " + foodType +
                "\nCity: " + city +
                "\nSafe Until: " + safeUntil
            );
        });

        actionCell.appendChild(detailsButton);

        if (status === "PENDING") {

            const acceptButton = document.createElement("button");
            acceptButton.className = "accept-btn";
            acceptButton.textContent = "Accept";

            acceptButton.addEventListener("click", function () {
                decideDonation(donation.donationId, "ACCEPTED");
            });

            const rejectButton = document.createElement("button");
            rejectButton.className = "reject-btn";
            rejectButton.textContent = "Reject";

            rejectButton.addEventListener("click", function () {
                decideDonation(donation.donationId, "REJECTED");
            });

            actionCell.prepend(acceptButton, rejectButton);
        }

        row.append(
            idCell,
            foodCell,
            quantityCell,
            donorCell,
            safeCell,
            locationCell,
            statusCell,
            actionCell
        );

        donationRecords.appendChild(row);

    });

}


// Accept or reject donation
async function decideDonation(donationId, decision) {

    let remarks = "";

    if (decision === "REJECTED") {
        remarks = prompt("Enter reason for rejecting this donation:");

        if (remarks === null) {
            return;
        }
    }

    if (!confirm("Are you sure you want to " + decision.toLowerCase() + " this donation?")) {
        return;
    }

    const formData = new URLSearchParams();

    formData.append("donationId", donationId);
    formData.append("decision", decision);
    formData.append("remarks", remarks);

    try {

        const response = await fetch(
            "http://localhost:8080/NGOService/donationDecision",
            {
                method: "POST",
                headers: {
                    "Authorization": "Bearer " + token,
                    "Content-Type": "application/x-www-form-urlencoded"
                },
                body: formData.toString()
            }
        );

        const data = await response.json();

        if (response.ok) {

            alert(data.message || "Donation decision saved successfully.");

            await loadDonations();

        } else {

            alert(data.message || "Unable to update donation.");

        }

    } catch (error) {

        console.error("Donation decision error:", error);

        alert("Unable to connect to NGOService.");

    }

}


// Search and filter donations
function filterDonations() {

    const searchValue = searchDonation.value.toLowerCase().trim();
    const foodValue = foodTypeFilter.value;
    const statusValue = statusFilter.value;

    const filteredDonations = donations.filter(donation => {

        const matchesSearch =
            (donation.foodName || "").toLowerCase().includes(searchValue);

        const matchesFood =
            foodValue === "all" ||
            (donation.foodType || "").toLowerCase() === foodValue.toLowerCase();

        const matchesStatus =
            statusValue === "all" ||
            (donation.status || "").toUpperCase() === statusValue.toUpperCase();

        return matchesSearch && matchesFood && matchesStatus;

    });

    displayDonations(filteredDonations);

}

searchDonation.addEventListener("input", filterDonations);
foodTypeFilter.addEventListener("change", filterDonations);
statusFilter.addEventListener("change", filterDonations);


// Logout
document.getElementById("logoutButton").addEventListener("click", function () {
    sessionStorage.clear();
});
