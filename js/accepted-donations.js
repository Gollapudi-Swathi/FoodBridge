
// Get authentication token
const token = sessionStorage.getItem("token");

// Get HTML elements
const tableBody = document.getElementById("acceptedDonationRecords");
const searchAccepted = document.getElementById("searchAccepted");
const assignmentFilter = document.getElementById("assignmentFilter");

const totalAccepted = document.getElementById("totalAccepted");
const awaitingAssignment = document.getElementById("awaitingAssignment");
const volunteerAssigned = document.getElementById("volunteerAssigned");

const loadingAccepted = document.getElementById("loadingAccepted");
const emptyAccepted = document.getElementById("emptyAccepted");
const errorAccepted = document.getElementById("errorAccepted");

// Store database records
let acceptedDonations = [];

// Get readable assignment status
function getAssignmentStatus(donation) {
    const status = String(donation.status || "").toUpperCase();

    return status === "ASSIGNED"
        ? "Assigned"
        : "Awaiting Assignment";
}

// Load volunteer details from AssignmentService
async function loadAssignmentDetails(donation) {

    if (getAssignmentStatus(donation) !== "Assigned") {
        return donation;
    }

    try {

        const response = await fetch(
            "http://localhost:8080/AssignmentService/assignmentDetails?donationId="
            + encodeURIComponent(donation.donationId),
            {
                method: "GET",
                headers: {
                    "Authorization": "Bearer " + token
                }
            }
        );

        if (!response.ok) {
            throw new Error("Unable to load assignment details");
        }

        const assignment = await response.json();

        if (assignment.status === "success" &&
            assignment.volunteer &&
            assignment.volunteer.status === "success") {

            donation.volunteerName =
                assignment.volunteer.fullName || "Name unavailable";

            donation.volunteerPhone =
                assignment.volunteer.phone || "Phone unavailable";

        } else {

            donation.volunteerName = "Details unavailable";
            donation.volunteerPhone = "";

        }

    } catch (error) {

        console.error(
            "Assignment details error for donation:",
            donation.donationId,
            error
        );

        donation.volunteerName = "Details unavailable";
        donation.volunteerPhone = "";

    }

    return donation;
}

// Load Accepted Donations
async function loadAcceptedDonations() {

    if (!token) {
        window.location.href = "../login.html";
        return;
    }

    try {

        loadingAccepted.hidden = false;
        emptyAccepted.hidden = true;
        errorAccepted.hidden = true;

        // Get accepted donations
        const response = await fetch(
            "http://localhost:8080/NGOService/acceptedDonations",
            {
                method: "GET",
                headers: {
                    "Authorization": "Bearer " + token
                }
            }
        );

        if (!response.ok) {
            throw new Error("Failed to load accepted donations.");
        }

        acceptedDonations = await response.json();

        console.log("Accepted Donations:", acceptedDonations);

        // Load volunteer details for assigned donations
        acceptedDonations = await Promise.all(
            acceptedDonations.map(function(donation) {
                return loadAssignmentDetails(donation);
            })
        );

        console.log("Donations with Volunteer Details:", acceptedDonations);

        displayAcceptedDonations();

    } catch (error) {

        console.error("Error:", error);

        errorAccepted.textContent = error.message;
        errorAccepted.hidden = false;

    } finally {

        loadingAccepted.hidden = true;

    }
}

// Display Accepted Donations
function displayAcceptedDonations() {

    tableBody.innerHTML = "";

    const searchValue = searchAccepted.value.toLowerCase().trim();
    const filterValue = assignmentFilter.value;

    const filteredDonations = acceptedDonations.filter(function(donation) {

        const foodName = String(donation.foodName || "").toLowerCase();
        const donorName = String(donation.donorName || "").toLowerCase();
        const donorId = String(donation.donorId || "").toLowerCase();
        const volunteerName = String(donation.volunteerName || "").toLowerCase();

        const matchesSearch =
            foodName.includes(searchValue) ||
            donorName.includes(searchValue) ||
            donorId.includes(searchValue) ||
            volunteerName.includes(searchValue);

        const assignmentStatus = getAssignmentStatus(donation);

        const matchesStatus =
            filterValue === "all" ||
            filterValue === assignmentStatus;

        return matchesSearch && matchesStatus;

    });

    // Empty message
    emptyAccepted.hidden = filteredDonations.length !== 0;

    // Generate table rows
    filteredDonations.forEach(function(donation) {

        const row = document.createElement("tr");

        const assignmentStatus = getAssignmentStatus(donation);

        row.dataset.assignment = assignmentStatus;

        function createCell(value) {
            const cell = document.createElement("td");
            cell.textContent = value;
            return cell;
        }

        // Donation ID
        row.appendChild(createCell("#" + donation.donationId));

        // Food Name
        row.appendChild(createCell(donation.foodName || "N/A"));

        // Quantity
        row.appendChild(
            createCell(
                (donation.quantity ?? "N/A") + " " + (donation.unit || "")
            )
        );

        // Donor
        row.appendChild(
            createCell(donation.donorName || "Unknown Donor")
        );

        // Safe Until
        let safeUntilText = "Not available";

        if (donation.safeUntil) {

            const safeDate = new Date(donation.safeUntil);

            if (!isNaN(safeDate.getTime())) {
                safeUntilText = safeDate.toLocaleString("en-IN");
            }
        }

        row.appendChild(createCell(safeUntilText));

        // Volunteer Name and Phone
        let volunteerText = "Not Assigned";

        if (assignmentStatus === "Assigned") {

            volunteerText = donation.volunteerName || "Details unavailable";

            if (donation.volunteerPhone) {
                volunteerText += " | " + donation.volunteerPhone;
            }

        }

        row.appendChild(createCell(volunteerText));

        // Assignment Status
        const statusCell = document.createElement("td");
        const statusSpan = document.createElement("span");

        if (assignmentStatus === "Assigned") {
            statusSpan.className = "status success status-text";
            statusSpan.textContent = "ASSIGNED";
        } else {
            statusSpan.className = "status pending status-text";
            statusSpan.textContent = "Awaiting Assignment";
        }

        statusCell.appendChild(statusSpan);
        row.appendChild(statusCell);

        // Action
        const actionCell = document.createElement("td");

        if (assignmentStatus === "Awaiting Assignment") {

            const assignLink = document.createElement("a");

            assignLink.href = "assign-volunteer.html";
            assignLink.className = "assign-link";
            assignLink.textContent = "Assign";

            actionCell.appendChild(assignLink);

        } else {

            actionCell.textContent = "Volunteer Assigned";

        }

        row.appendChild(actionCell);

        tableBody.appendChild(row);

    });

    updateAcceptedStats();
}

// Update Statistics
function updateAcceptedStats() {

    const total = acceptedDonations.length;

    const assigned = acceptedDonations.filter(function(donation) {
        return getAssignmentStatus(donation) === "Assigned";
    }).length;

    const awaiting = total - assigned;

    totalAccepted.textContent = total;
    awaitingAssignment.textContent = awaiting;
    volunteerAssigned.textContent = assigned;
}

// Search Donations
searchAccepted.addEventListener("input", function() {
    displayAcceptedDonations();
});

// Assignment Filter
assignmentFilter.addEventListener("change", function() {
    displayAcceptedDonations();
});

// Load records when page opens
loadAcceptedDonations();
