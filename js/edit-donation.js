
const baseURL = "http://localhost:8080/DonationService";

// Get logged-in user details
const token = sessionStorage.getItem("token");
const role = sessionStorage.getItem("role");

// Get HTML elements
const form = document.getElementById("editDonationForm");
const loadingMessage = document.getElementById("loadingMessage");
const pageMessage = document.getElementById("pageMessage");
const updateButton = document.getElementById("updateButton");

// Button elements
const backButton = document.getElementById("backButton");
const cancelButton = document.getElementById("cancelButton");
const logoutButton = document.getElementById("logoutButton");

// Check login
if (!token || role !== "DONOR") {
    window.location.href = "../login.html";
} else {
    loadDonationDetails();
}

// Back button
backButton.addEventListener("click", function () {
    window.location.href = "my-donations.html";
});

// Cancel button
cancelButton.addEventListener("click", function () {
    window.location.href = "my-donations.html";
});

// Logout button
logoutButton.addEventListener("click", function () {
    sessionStorage.clear();
    window.location.href = "../login.html";
});

// Get donation ID from URL
const params = new URLSearchParams(window.location.search);
const donationId = params.get("donationId");

// Load existing donation details
async function loadDonationDetails() {

    if (!donationId || !/^\d+$/.test(donationId)) {
        showMessage("Invalid donation ID.", "error");
        loadingMessage.style.display = "none";
        form.style.display = "none";
        return;
    }

    try {

        const response = await fetch(
            `${baseURL}/getDonationDetails?donationId=${encodeURIComponent(donationId)}`,
            {
                method: "GET",
                headers: {
                    "Authorization": "Bearer " + token
                }
            }
        );

        const result = await response.json();

        if (!response.ok || result.status !== "success") {
            throw new Error(result.message || "Unable to load donation details.");
        }

        const donation = result.donation;

        // Only pending donations can be edited
        if (donation.status !== "PENDING") {
            showMessage("Only pending donations can be edited.", "error");
            form.style.display = "none";
            loadingMessage.style.display = "none";
            return;
        }

        // Fill the form with existing values
        document.getElementById("donationId").value = donation.donationId;
        document.getElementById("foodName").value = donation.foodName || "";
        document.getElementById("foodType").value = donation.foodType || "";
        document.getElementById("description").value = donation.description || "";
        document.getElementById("quantity").value = donation.quantity || "";
        document.getElementById("unit").value = donation.unit || "";

        document.getElementById("preparedAt").value =
            formatDateTime(donation.preparedAt);

        document.getElementById("safeUntil").value =
            formatDateTime(donation.safeUntil);

        document.getElementById("storageType").value =
            donation.storageType || "";

        document.getElementById("packagingStatus").value =
            donation.packagingStatus || "";

        document.getElementById("address").value = donation.address || "";
        document.getElementById("city").value = donation.city || "";
        document.getElementById("pincode").value = donation.pincode || "";

        document.getElementById("availableFrom").value =
            formatDateTime(donation.availableFrom);

        document.getElementById("availableUntil").value =
            formatDateTime(donation.availableUntil);

        document.getElementById("instructions").value =
            donation.instructions || "";

        loadingMessage.style.display = "none";
        form.style.display = "block";

    } catch (error) {
        loadingMessage.style.display = "none";
        form.style.display = "none";
        showMessage(error.message, "error");
    }
}

// Convert SQL datetime into datetime-local format
function formatDateTime(value) {

    if (!value) {
        return "";
    }

    return String(value).replace(" ", "T").slice(0, 16);
}

// Update donation
form.addEventListener("submit", async function (event) {

    event.preventDefault();

    const foodName = document.getElementById("foodName").value.trim();
    const quantity = Number(document.getElementById("quantity").value);

    const preparedAt = new Date(
        document.getElementById("preparedAt").value
    );

    const safeUntil = new Date(
        document.getElementById("safeUntil").value
    );

    const availableFrom = new Date(
        document.getElementById("availableFrom").value
    );

    const availableUntil = new Date(
        document.getElementById("availableUntil").value
    );

    // Basic validation
    if (foodName === "") {
        showMessage("Please enter the food name.", "error");
        return;
    }

    if (!Number.isFinite(quantity) || quantity <= 0) {
        showMessage("Please enter a valid quantity.", "error");
        return;
    }

    if (
        Number.isNaN(preparedAt.getTime()) ||
        Number.isNaN(safeUntil.getTime()) ||
        safeUntil <= preparedAt
    ) {
        showMessage("Safe-until time must be after prepared time.", "error");
        return;
    }

    if (
        Number.isNaN(availableFrom.getTime()) ||
        Number.isNaN(availableUntil.getTime()) ||
        availableUntil <= availableFrom
    ) {
        showMessage("Pickup end time must be after pickup start time.", "error");
        return;
    }

    // Disable button while updating
    updateButton.disabled = true;
    updateButton.textContent = "Updating...";

    try {

        // Use URLSearchParams because the servlet reads request.getParameter()
        const formData = new URLSearchParams(new FormData(form));

        const response = await fetch(`${baseURL}/updateDonation`, {
            method: "POST",
            headers: {
                "Authorization": "Bearer " + token,
                "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8"
            },
            body: formData
        });

        const result = await response.json();

        if (!response.ok || result.status !== "success") {
            throw new Error(result.message || "Donation update failed.");
        }

        showMessage("Donation updated successfully!", "success");

        setTimeout(function () {
            window.location.href = "my-donations.html";
        }, 1000);

    } catch (error) {

        showMessage(error.message, "error");

        updateButton.disabled = false;
        updateButton.textContent = "Update Donation";
    }
});

// Display messages
function showMessage(message, type) {

    pageMessage.textContent = message;
    pageMessage.className = type;
    pageMessage.style.display = "block";
}
