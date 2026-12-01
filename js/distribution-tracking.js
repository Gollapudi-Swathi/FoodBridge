
const DISTRIBUTION_REPORTS_URL =
    "http://localhost:8080/DistributionService/ngoDistributionReports";

const UPDATE_VERIFICATION_URL =
    "http://localhost:8080/DistributionService/updateDistributionVerification";


// HTML Elements
const distributionTable = document.getElementById("distributionTable");
const distributionTableBody = document.getElementById("distributionTableBody");

const searchDistribution = document.getElementById("searchDistribution");
const distributionFilter = document.getElementById("distributionFilter");

const pendingVerification = document.getElementById("pendingVerification");
const totalCollected = document.getElementById("totalCollected");
const totalDistributed = document.getElementById("totalDistributed");

const noDistribution = document.getElementById("noDistribution");

const verificationModal = document.getElementById("verificationModal");
const reportInformation = document.getElementById("reportInformation");
const verificationRemarks = document.getElementById("verificationRemarks");

const confirmVerification = document.getElementById("confirmVerification");
const rejectReport = document.getElementById("rejectReport");
const closeModal = document.getElementById("closeModal");


// Data
let distributionReports = [];
let selectedReport = null;


// Get JWT Token
function getToken() {
    return sessionStorage.getItem("token") ||
           localStorage.getItem("token");
}


// Format Quantity
function formatQuantity(quantity) {
    const value = Number(quantity || 0);

    return Number.isInteger(value)
        ? value.toString()
        : value.toFixed(2);
}


// Display Status
function getDisplayStatus(status) {

    if (status === "PENDING") {
        return "Pending Verification";
    }

    if (status === "VERIFIED") {
        return "Verified";
    }

    if (status === "REJECTED") {
        return "Rejected";
    }

    return status || "Unknown";
}


// Load Reports
async function loadDistributionReports() {

    const token = getToken();

    if (!token) {
        alert("Session expired. Please login again.");
        window.location.href = "../login.html";
        return;
    }

    try {

        const response = await fetch(DISTRIBUTION_REPORTS_URL, {
            method: "GET",
            headers: {
                "Authorization": "Bearer " + token
            }
        });

        const data = await response.json();

        if (!response.ok || data.status !== "success") {
            throw new Error(data.message || "Unable to load reports.");
        }

        distributionReports = Array.isArray(data.reports)
            ? data.reports
            : [];

        renderDistributionReports();
        updateStatistics();
        filterDistribution();

    } catch (error) {

        console.error("Distribution reports loading error:", error);

        distributionTableBody.innerHTML = "";

        noDistribution.hidden = false;
        noDistribution.textContent =
            "Unable to load distribution reports. Please try again.";

    }
}


// Render Reports
function renderDistributionReports() {

    distributionTableBody.innerHTML = "";

    if (distributionReports.length === 0) {
        noDistribution.hidden = false;
        return;
    }

    noDistribution.hidden = true;

    distributionReports.forEach(report => {

        const row = document.createElement("tr");

        row.dataset.reportId = report.reportId;

        const status = report.verificationStatus || "PENDING";

        const actionButton = status === "PENDING"
            ? `<button type="button" class="verify-btn" data-action="verify">Verify</button>`
            : `<button type="button" class="view-report-btn" data-action="view">View</button>`;

        row.innerHTML = `
            <td>#${report.reportId}</td>

            <td>${escapeHTML(report.foodName || "N/A")}</td>

            <td>Volunteer #${report.volunteerId || "N/A"}</td>

            <td>${formatQuantity(report.collectedQuantity)}</td>

            <td>${formatQuantity(report.distributedQuantity)}</td>

            <td>${formatQuantity(report.remainingQuantity)}</td>

            <td>
                <span class="status-badge ${status.toLowerCase()}">
                    ${getDisplayStatus(status)}
                </span>
            </td>

            <td>${actionButton}</td>
        `;

        distributionTableBody.appendChild(row);

    });

}


// Escape HTML values before inserting them into table cells
function escapeHTML(value) {

    return String(value).replace(/[&<>"']/g, character => {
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


// Update Statistics
function updateStatistics() {

    let collected = 0;
    let distributed = 0;
    let pending = 0;

    distributionReports.forEach(report => {

        collected += Number(report.collectedQuantity || 0);

        distributed += Number(report.distributedQuantity || 0);

        if ((report.verificationStatus || "PENDING") === "PENDING") {
            pending++;
        }

    });

    totalCollected.textContent = formatQuantity(collected);

    totalDistributed.textContent = formatQuantity(distributed);

    pendingVerification.textContent = pending;

}


// Search and Filter
function filterDistribution() {

    const searchValue = searchDistribution.value.toLowerCase().trim();

    const selectedStatus = distributionFilter.value;

    const rows = distributionTableBody.querySelectorAll("tr");

    let visibleCount = 0;

    rows.forEach(row => {

        const reportId = row.dataset.reportId;

        const report = distributionReports.find(
            item => String(item.reportId) === String(reportId)
        );

        if (!report) {
            row.hidden = true;
            return;
        }

        const foodName = String(report.foodName || "").toLowerCase();

        const status = report.verificationStatus || "PENDING";

        const matchesSearch =
            foodName.includes(searchValue) ||
            String(report.reportId).includes(searchValue);

        const matchesStatus =
            selectedStatus === "ALL" ||
            status === selectedStatus;

        row.hidden = !(matchesSearch && matchesStatus);

        if (!row.hidden) {
            visibleCount++;
        }

    });

    noDistribution.hidden = visibleCount !== 0;

    if (distributionReports.length === 0) {
        noDistribution.textContent = "No distribution reports found.";
    } else if (visibleCount === 0) {
        noDistribution.textContent =
            "No reports match your search or selected filter.";
    }

}


// Open Review Modal
function openReviewModal(report, action) {

    if (!verificationModal || !reportInformation || !verificationRemarks) {
        console.error("Verification modal elements are missing.");
        alert("Verification modal could not be found. Check the HTML.");
        return;
    }

    selectedReport = report;

    const details = [
        "Report ID: #" + report.reportId,
        "Assignment ID: #" + report.assignmentId,
        "Food Name: " + (report.foodName || "N/A"),
        "Volunteer ID: " + (report.volunteerId || "N/A"),
        "Assigned Quantity: " + formatQuantity(report.assignedQuantity),
        "Collected Quantity: " + formatQuantity(report.collectedQuantity),
        "Distributed Quantity: " + formatQuantity(report.distributedQuantity),
        "Remaining Quantity: " + formatQuantity(report.remainingQuantity),
        "Collection Date: " + (report.collectionDate || "N/A"),
        "Distribution Date: " + (report.distributionDate || "N/A"),
        "Location: " + (report.distributionLocation || "N/A"),
        "Volunteer Remarks: " + (report.remarks || "N/A"),
        "Current Status: " + getDisplayStatus(report.verificationStatus)
    ];

    reportInformation.textContent = details.join("\n");

    verificationRemarks.value = report.ngoRemarks || "";

    if (action === "view") {

        selectedReport = null;

        alert(details.join("\n"));

        return;
    }

    verificationModal.hidden = false;

    console.log("Verification modal opened for report:", report.reportId);

}


// Close Modal
function closeReviewModal() {

    verificationModal.hidden = true;

    selectedReport = null;

    verificationRemarks.value = "";

}


// Update Verification Status
async function updateReportStatus(newStatus) {

    if (!selectedReport) {
        alert("Please select a distribution report.");
        return;
    }

    const token = getToken();

    if (!token) {
        alert("Session expired. Please login again.");
        window.location.href = "../login.html";
        return;
    }

    const ngoRemarks = verificationRemarks.value.trim();

    if (newStatus === "REJECTED" && ngoRemarks === "") {
        alert("Please enter a reason before rejecting the report.");
        verificationRemarks.focus();
        return;
    }

    const requestData = {
        reportId: selectedReport.reportId,
        status: newStatus,
        ngoRemarks: ngoRemarks
    };

    try {

        confirmVerification.disabled = true;
        rejectReport.disabled = true;

        const response = await fetch(UPDATE_VERIFICATION_URL, {

            method: "POST",

            headers: {
                "Authorization": "Bearer " + token,
                "Content-Type": "application/json"
            },

            body: JSON.stringify(requestData)

        });

        const data = await response.json();

        if (!response.ok || data.status !== "success") {
            throw new Error(data.message || "Verification update failed.");
        }

        alert(data.message || "Report status updated successfully.");

        closeReviewModal();

        // Reload the latest database records
        await loadDistributionReports();

    } catch (error) {

        console.error("Verification update error:", error);

        alert(error.message || "Unable to update report status.");

    } finally {

        confirmVerification.disabled = false;
        rejectReport.disabled = false;

    }

}


// Table Button Click
distributionTableBody.addEventListener("click", function(event) {

    const button = event.target.closest("button[data-action]");

    if (!button) {
        return;
    }

    const row = button.closest("tr");

    if (!row) {
        return;
    }

    const reportId = row.dataset.reportId;

    const report = distributionReports.find(
        item => String(item.reportId) === String(reportId)
    );

    if (!report) {
        console.error("Report not found:", reportId);
        return;
    }

    console.log("Button clicked:", button.dataset.action);
    console.log("Selected report:", report);

    openReviewModal(report, button.dataset.action);

});


// Verify Button
confirmVerification.addEventListener("click", function() {
    updateReportStatus("VERIFIED");
});


// Reject Button
rejectReport.addEventListener("click", function() {
    updateReportStatus("REJECTED");
});


// Close Button
closeModal.addEventListener("click", closeReviewModal);


// Close when clicking outside modal content
verificationModal.addEventListener("click", function(event) {

    if (event.target === verificationModal) {
        closeReviewModal();
    }

});


// Search Listener
searchDistribution.addEventListener("input", filterDistribution);


// Filter Listener
distributionFilter.addEventListener("change", filterDistribution);


// Initial Load
document.addEventListener("DOMContentLoaded", loadDistributionReports);
