
// ============================================
// FOODBRIDGE - DONATION DETAILS
// ============================================

// Backend URL
const baseURL = "http://localhost:8080/DonationService";

// Login details
const token = sessionStorage.getItem("token");
const role = sessionStorage.getItem("role");

// HTML elements
const loadingMessage = document.getElementById("loadingMessage");
const pageMessage = document.getElementById("pageMessage");
const donationContent = document.getElementById("donationContent");

// Get donation ID from URL
const params = new URLSearchParams(window.location.search);

// Support both ?donationId=1 and ?id=1
const donationId = (
    params.get("donationId") || params.get("id") || ""
).trim();


// ============================================
// PAGE INITIALIZATION
// ============================================

document.addEventListener("DOMContentLoaded", function () {

    // Logout button
    const logoutButton = document.getElementById("logoutButton");

    if (logoutButton) {
        logoutButton.addEventListener("click", function (event) {
            event.preventDefault();
            sessionStorage.clear();
            window.location.href = "../login.html";
        });
    }

    // Check authentication
    if (!token || role !== "DONOR") {
        window.location.href = "../login.html";
        return;
    }

    // Validate donation ID
    if (!donationId || !/^[1-9]\d*$/.test(donationId)) {
        showMessage("Invalid donation ID. Please open the donation using the View button.");
        return;
    }

    // Load donation details
    loadDonationDetails();
});


// ============================================
// LOAD DONATION DETAILS
// ============================================

async function loadDonationDetails() {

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
            throw new Error(
                result.message || "Unable to retrieve donation details."
            );
        }

        if (!result.donation) {
            throw new Error("Donation information was not found.");
        }

        // Display database information
        displayDonation(result.donation);

        // Hide loading message
        if (loadingMessage) {
            loadingMessage.style.display = "none";
        }

        // Show donation content
        if (donationContent) {
            donationContent.style.display = "block";
        }

    } catch (error) {

        console.error("Donation Details Error:", error);
        showMessage(error.message || "Something went wrong.");

    }
}


// ============================================
// DISPLAY DONATION INFORMATION
// ============================================

function displayDonation(donation) {

    // Donation overview
    setText("donationId", "#" + donation.donationId);
    setText("donationStatus", donation.status);

    const statusElement = document.getElementById("donationStatus");

    if (statusElement) {
        statusElement.className =
            "status " + String(donation.status || "").toLowerCase();
    }

    setText("overviewFoodName", donation.foodName);
    setText("overviewFoodType", donation.foodType);

    setText(
        "overviewQuantity",
        `${donation.quantity ?? "--"} ${donation.unit || ""}`.trim()
    );

    setText("submittedDate", formatDate(donation.submittedDate));
    setText("overviewFoodCategory", donation.foodType);
    setText("currentStatus", getStatusDescription(donation.status));


    // Food information
    setText("foodName", donation.foodName);
    setText("foodType", donation.foodType);
    setText("preparedAt", formatDateTime(donation.preparedAt));
    setText("safeUntil", formatDateTime(donation.safeUntil));
    setText("storageType", donation.storageType);
    setText("packagingStatus", donation.packagingStatus);
    setText("description", donation.description);


    // Pickup information
    setText("pickupAddress", donation.address);
    setText("pickupCity", donation.city);
    setText("pickupPincode", donation.pincode);
    setText("availableFrom", formatDateTime(donation.availableFrom));
    setText("availableUntil", formatDateTime(donation.availableUntil));
    setText("pickupInstructions", donation.instructions);


    // NGO and volunteer information
    // These will be connected after implementing the other services.
    setText("ngoName", "Not Assigned Yet");
    setText("volunteerName", "Not Assigned Yet");

    setText("pickupStatus", getPickupStatus(donation.status));
    setText("distributionStatus", getDistributionStatus(donation.status));


    // Distribution summary
    // These values will come from DistributionService later.
    setText("collectedQuantity", "--");
    setText("distributedQuantity", "--");
    setText("remainingQuantity", "--");


    // Update progress timeline
    updateProgress(donation.status, donation.submittedDate);
}


// ============================================
// SET HTML ELEMENT VALUES
// ============================================

function setText(elementId, value) {

    const element = document.getElementById(elementId);

    if (!element) {
        return;
    }

    if (value !== null && value !== undefined && value !== "") {
        element.textContent = value;
    } else {
        element.textContent = "--";
    }
}


// ============================================
// DATE FORMATTING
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
        month: "long",
        year: "numeric"
    });
}


function formatDateTime(value) {

    if (!value) {
        return "--";
    }

    const date = new Date(String(value).replace(" ", "T"));

    if (isNaN(date.getTime())) {
        return value;
    }

    return date.toLocaleString("en-IN", {
        day: "2-digit",
        month: "short",
        year: "numeric",
        hour: "2-digit",
        minute: "2-digit",
        hour12: true
    });
}


// ============================================
// DONATION STATUS DESCRIPTION
// ============================================

function getStatusDescription(status) {

    const descriptions = {

        PENDING: "Waiting for NGO acceptance",
        AVAILABLE: "Available for NGO acceptance",
        ACCEPTED: "Accepted by NGO",
        ASSIGNED: "Volunteer assigned",
        PICKED_UP: "Food picked up",
        DISTRIBUTED: "Food distributed",
        COMPLETED: "Donation completed",
        CANCELLED: "Donation cancelled",
        EXPIRED: "Donation expired"

    };

    return descriptions[status] || status || "--";
}


// ============================================
// PICKUP STATUS
// ============================================

function getPickupStatus(status) {

    const statuses = {

        PENDING: "Waiting for Assignment",
        AVAILABLE: "Waiting for Assignment",
        ACCEPTED: "Waiting for Volunteer",
        ASSIGNED: "Volunteer Assigned",
        PICKED_UP: "Food Picked Up",
        DISTRIBUTED: "Pickup Completed",
        COMPLETED: "Pickup Completed",
        CANCELLED: "Cancelled",
        EXPIRED: "Expired"

    };

    return statuses[status] || "Not Started";
}


// ============================================
// DISTRIBUTION STATUS
// ============================================

function getDistributionStatus(status) {

    const statuses = {

        PENDING: "Not Started",
        AVAILABLE: "Not Started",
        ACCEPTED: "Not Started",
        ASSIGNED: "Not Started",
        PICKED_UP: "Waiting for Distribution",
        DISTRIBUTED: "Awaiting NGO Verification",
        COMPLETED: "Verified and Completed",
        CANCELLED: "Cancelled",
        EXPIRED: "Expired"

    };

    return statuses[status] || "Not Started";
}


// ============================================
// DONATION PROGRESS TIMELINE
// ============================================

function updateProgress(status, submittedDate) {

    const timeline = document.querySelectorAll(".timeline-item");

    const steps = [
        "PENDING",
        "AVAILABLE",
        "ASSIGNED",
        "PICKED_UP",
        "DISTRIBUTED",
        "COMPLETED"
    ];

    // Treat ACCEPTED as the NGO acceptance stage
    let currentStatus = status;

    if (currentStatus === "ACCEPTED") {
        currentStatus = "AVAILABLE";
    }

    const currentIndex = steps.indexOf(currentStatus);

    timeline.forEach(function (item, index) {

        const circle = item.querySelector(".timeline-circle");

        item.classList.remove("active", "completed");

        if (!circle) {
            return;
        }

        if (currentIndex >= 0 && index < currentIndex) {

            item.classList.add("completed");
            circle.textContent = "✓";

        } else if (index === currentIndex) {

            item.classList.add("active");
            circle.textContent = "✓";

        } else {

            circle.textContent = index + 1;

        }
    });

    setText("progressSubmittedDate", formatDate(submittedDate));
}


// ============================================
// ERROR MESSAGE
// ============================================

function showMessage(message) {

    if (loadingMessage) {
        loadingMessage.style.display = "none";
    }

    if (donationContent) {
        donationContent.style.display = "none";
    }

    if (pageMessage) {
        pageMessage.textContent = message;
        pageMessage.style.display = "block";
    }
}
