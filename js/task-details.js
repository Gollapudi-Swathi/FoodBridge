
const API_URL =
    "http://localhost:8080/AssignmentService/volunteerAssignments";

const PROFILE_URL =
    "http://localhost:8080/VolunteerService/volunteerProfile";

const DONATION_DETAILS_URL =
    "http://localhost:8080/DonationService/getDonationDetails";

const NGO_PROFILE_URL =
    "http://localhost:8080/NGOService/ngoProfile";

const PICKUP_STATUS_URL =
    "http://localhost:8080/AssignmentService/updatePickupStatus";

const DISTRIBUTION_STATUS_URL =
    "http://localhost:8080/AssignmentService/updateDistributionStatus";

const token = sessionStorage.getItem("token");

const params = new URLSearchParams(window.location.search);
const selectedAssignmentId = params.get("assignmentId");

let currentAssignment = null;


// Set text safely
function setText(id, value) {

    const element = document.getElementById(id);

    if (!element) return;

    element.textContent =
        value === null || value === undefined || value === ""
            ? "Not available"
            : value;
}


// Format date
function formatDate(value) {

    if (!value) return "Not available";

    return new Date(value + "T00:00:00")
        .toLocaleDateString("en-GB");
}


// Format date and time
function formatDateTime(value) {

    if (!value) return "Not available";

    const date = new Date(
        String(value).replace(" ", "T")
    );

    if (isNaN(date.getTime())) return value;

    return date.toLocaleString("en-GB");
}


// Format status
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


// Update confirmation button states
function updateActionButtons(assignment) {

    const pickupButton =
        document.getElementById("confirmPickupBtn");

    const distributionButton =
        document.getElementById("confirmDistributionBtn");

    if (!pickupButton || !distributionButton) return;

    const pickedUp = assignment.pickupStatus === "PICKED_UP";

    const distributed =
        assignment.distributionStatus === "DISTRIBUTED" ||
        assignment.distributionStatus === "COMPLETED";

    pickupButton.disabled = pickedUp || distributed;

    distributionButton.disabled = !pickedUp || distributed;

    if (pickedUp && !distributed) {
        pickupButton.textContent = "Pickup Confirmed";
        distributionButton.textContent = "Confirm Distribution";
    }

    if (distributed) {
        pickupButton.textContent = "Pickup Confirmed";
        distributionButton.textContent = "Distribution Confirmed";
    }

    if (!pickedUp && !distributed) {
        pickupButton.textContent = "Confirm Pickup";
        distributionButton.textContent = "Confirm Distribution";
    }
}


// Display action messages
function showActionMessage(message, success) {

    const element = document.getElementById("taskActionMessage");

    if (!element) return;

    element.textContent = message;

    element.style.color = success ? "green" : "red";
}


// Update pickup or distribution status
async function updateTaskStatus(url, successMessage) {

    if (!token || !currentAssignment) {
        showActionMessage("Please login again.", false);
        return;
    }

    const pickupButton =
        document.getElementById("confirmPickupBtn");

    const distributionButton =
        document.getElementById("confirmDistributionBtn");

    if (pickupButton) pickupButton.disabled = true;
    if (distributionButton) distributionButton.disabled = true;

    showActionMessage("Updating task status...", true);

    try {

        const response = await fetch(url, {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "Authorization": "Bearer " + token
            },
            body: JSON.stringify({
                assignmentId: currentAssignment.assignmentId
            })
        });

        const data = await response.json();

        if (!response.ok || data.status !== "success") {
            throw new Error(data.message || "Unable to update task status");
        }

        showActionMessage(successMessage, true);

        // Reload assignment information from database
        await loadTaskDetails();

    } catch (error) {

        console.error("Task status update error:", error);

        showActionMessage(error.message, false);

        if (currentAssignment) {
            updateActionButtons(currentAssignment);
        }
    }
}


// Confirm pickup button
function confirmPickup() {

    if (!currentAssignment) return;

    if (currentAssignment.pickupStatus !== "ASSIGNED") {
        showActionMessage("Pickup has already been confirmed.", false);
        return;
    }

    updateTaskStatus(
        PICKUP_STATUS_URL,
        "Food pickup confirmed successfully!"
    );
}


// Confirm distribution button
function confirmDistribution() {

    if (!currentAssignment) return;

    if (currentAssignment.pickupStatus !== "PICKED_UP") {
        showActionMessage("Please confirm pickup first.", false);
        return;
    }

    updateTaskStatus(
        DISTRIBUTION_STATUS_URL,
        "Food distribution confirmed successfully!"
    );
}


// Connect button events
document.addEventListener("DOMContentLoaded", function () {

    const pickupButton =
        document.getElementById("confirmPickupBtn");

    const distributionButton =
        document.getElementById("confirmDistributionBtn");

    if (pickupButton) {
        pickupButton.addEventListener("click", confirmPickup);
    }

    if (distributionButton) {
        distributionButton.addEventListener("click", confirmDistribution);
    }

});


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

            setText("volunteerName", name);

            setText(
                "volunteerInitials",
                name.charAt(0).toUpperCase()
            );
        }

    } catch (error) {

        console.error("Profile error:", error);
    }
}


// Load selected assignment
async function loadTaskDetails() {

    if (!token) {

        setText("taskHeading", "Please login again");
        setText("pickupInstructions", "Your login session is missing.");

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

        const assignments = data.assignments || [];

        let assignment;

        if (selectedAssignmentId) {

            assignment = assignments.find(a =>
                String(a.assignmentId) === String(selectedAssignmentId)
            );

        } else {

            assignment = assignments[0];
        }

        if (!assignment) {

            currentAssignment = null;

            setText("taskHeading", "Assignment not found");

            setText(
                "pickupInstructions",
                "This assignment does not exist or does not belong to your account."
            );

            return;
        }

        currentAssignment = assignment;

        displayTask(assignment);

        updateActionButtons(assignment);

        // Load food and donor information
        loadDonationDetails(assignment.donationId);

        // Load assigned NGO information
        loadNGODetails(assignment.ngoId);

    } catch (error) {

        console.error("Task details error:", error);

        setText("taskHeading", "Unable to load task");

        setText(
            "pickupInstructions",
            "Unable to retrieve assignment information. Please try again."
        );
    }
}


// Display assignment information
function displayTask(assignment) {

    const status = getStatus(assignment);

    setText(
        "assignmentId",
        "ASSIGNMENT ID: #" + assignment.assignmentId
    );

    setText(
        "taskHeading",
        "Donation #" + assignment.donationId + " Collection"
    );

    const statusElement = document.getElementById("taskStatus");

    if (statusElement) {

        statusElement.textContent = status.replace("_", " ");

        statusElement.className = "status " + (
            status === "COMPLETED" ? "completed" :
            status === "PICKED_UP" ? "picked-up" :
            status === "DISTRIBUTED" ? "accepted" :
            "assigned"
        );
    }

    setText("pickupAddress", assignment.pickupAddress);

    setText("pickupDate", formatDate(assignment.pickupDate));

    setText(
        "pickupTime",
        assignment.pickupTime
            ? assignment.pickupTime.substring(0, 5)
            : "Not available"
    );

    setText(
        "pickupInstructions",
        assignment.instructions || "No additional pickup instructions."
    );
}


// Load donation details
async function loadDonationDetails(donationId) {

    try {

        const response = await fetch(
            DONATION_DETAILS_URL +
            "?donationId=" + encodeURIComponent(donationId),
            {
                headers: {
                    "Authorization": "Bearer " + token
                }
            }
        );

        const data = await response.json();

        if (!response.ok || data.status !== "success") {
            throw new Error(data.message || "Unable to load donation details");
        }

        const donation = data.donation;

        if (!donation) {
            throw new Error("Donation information not found");
        }

        displayDonationDetails(donation);

    } catch (error) {

        console.error("Donation details error:", error);

        setText("foodName", "Unable to load");
        setText("foodType", "Unable to load");
        setText("foodQuantity", "Unable to load");
        setText("preparedAt", "Unable to load");
        setText("safeUntil", "Unable to load");
        setText("storageType", "Unable to load");
        setText("donorName", "Unable to load");
        setText("contactPerson", "Unable to load");
        setText("donorPhone", "Unable to load");
        setText("donorEmail", "Unable to load");
    }
}


// Display food and donor information
function displayDonationDetails(donation) {

    setText("foodName", donation.foodName);
    setText("foodType", donation.foodType);

    const quantity =
        (donation.quantity ?? "") +
        (donation.unit ? " " + donation.unit : "");

    setText("foodQuantity", quantity);

    setText("preparedAt", formatDateTime(donation.preparedAt));
    setText("safeUntil", formatDateTime(donation.safeUntil));
    setText("storageType", donation.storageType);

    setText("donorName", donation.donorName);
    setText("contactPerson", donation.donorName);
    setText("donorPhone", donation.donorPhone);
    setText("donorEmail", donation.donorEmail);

    const currentAddress = document.getElementById("pickupAddress");

    if (
        donation.address &&
        currentAddress &&
        (!currentAddress.textContent ||
         currentAddress.textContent === "Not available")
    ) {

        setText(
            "pickupAddress",
            donation.address + ", " +
            (donation.city || "") + " " +
            (donation.pincode || "")
        );
    }
}


// Load assigned NGO details
async function loadNGODetails(ngoId) {

    try {

        if (!ngoId || Number(ngoId) <= 0) {
            throw new Error("NGO ID is missing from assignment");
        }

        const response = await fetch(
            NGO_PROFILE_URL +
            "?ngoId=" + encodeURIComponent(ngoId),
            {
                method: "GET",
                headers: {
                    "Authorization": "Bearer " + token
                }
            }
        );

        const data = await response.json();

        if (!response.ok || data.status !== "success") {
            throw new Error(data.message || "Unable to load NGO details");
        }

        displayNGODetails(data);

    } catch (error) {

        console.error("NGO details error:", error);

        setText("ngoName", "Unable to load");
        setText("distributionLocation", "Unable to load");
        setText("ngoContact", "Unable to load");
    }
}


// Display NGO information
function displayNGODetails(ngo) {

    setText("ngoName", ngo.organizationName);

    const location = [
        ngo.address,
        ngo.city,
        ngo.state,
        ngo.pincode
    ].filter(Boolean).join(", ");

    setText("distributionLocation", location);

    const contact = [
        ngo.contactPerson,
        ngo.phone
    ].filter(Boolean).join(" - ");

    setText("ngoContact", contact);
}


// Start
if (token) {

    loadVolunteerProfile();
    loadTaskDetails();

} else {

    setText("taskHeading", "Please login again");
    setText("pickupInstructions", "Your login session is missing.");
}
