
const verificationSearch = document.getElementById("verificationSearch");
const verificationStatusFilter =
    document.getElementById("verificationStatusFilter");

const verificationTable = document.getElementById("verificationTable");
const noVerificationRequests =
    document.getElementById("noVerificationRequests");

const verificationRows = Array.from(
    verificationTable.querySelectorAll("tbody tr")
);

const verificationModal = document.getElementById("verificationModal");
const ngoReviewDetails = document.getElementById("ngoReviewDetails");
const adminRemarks = document.getElementById("adminRemarks");
const verificationMessage = document.getElementById("verificationMessage");

const approveNGO = document.getElementById("approveNGO");
const rejectNGO = document.getElementById("rejectNGO");
const closeVerification = document.getElementById("closeVerification");

let selectedRow = null;

// Search and filter
function filterVerificationRequests() {

    const searchValue = verificationSearch.value.toLowerCase();
    const statusValue = verificationStatusFilter.value;

    let visibleCount = 0;

    verificationRows.forEach(row => {

        const rowText = row.innerText.toLowerCase();
        const status = row.dataset.status;

        const matchesSearch = rowText.includes(searchValue);

        const matchesStatus =
            statusValue === "all" || status === statusValue;

        if (matchesSearch && matchesStatus) {
            row.style.display = "";
            visibleCount++;
        } else {
            row.style.display = "none";
        }

    });

    noVerificationRequests.style.display =
        visibleCount === 0 ? "block" : "none";
}

// Update statistics
function updateVerificationStatistics() {

    let pending = 0;
    let approved = 0;
    let rejected = 0;

    verificationRows.forEach(row => {

        if (row.dataset.status === "pending") {
            pending++;
        }

        if (row.dataset.status === "verified") {
            approved++;
        }

        if (row.dataset.status === "rejected") {
            rejected++;
        }

    });

    document.getElementById("totalRequests").textContent =
        verificationRows.length;

    document.getElementById("pendingRequests").textContent =
        pending;

    document.getElementById("approvedRequests").textContent =
        approved;

    document.getElementById("rejectedRequests").textContent =
        rejected;
}

// Open NGO review modal
verificationTable.addEventListener("click", function(event) {

    // Demo document information
    if (event.target.classList.contains("document-btn")) {

        const documentName = event.target.dataset.document;

        alert(
            "Submitted Document:\n" +
            documentName +
            "\n\nThis is a sample document name. Actual document preview " +
            "will be connected to the backend later."
        );

        return;
    }

    // Open review modal
    if (event.target.classList.contains("review-btn")) {

        selectedRow = event.target.closest("tr");

        const cells = selectedRow.querySelectorAll("td");

        ngoReviewDetails.innerHTML = `
            <p><strong>Request ID:</strong> ${cells[0].textContent}</p>
            <p><strong>Organization:</strong> ${cells[1].textContent}</p>
            <p><strong>Registration No:</strong> ${cells[2].textContent}</p>
            <p><strong>Contact Person:</strong> ${cells[3].textContent}</p>
            <p><strong>City:</strong> ${cells[4].textContent}</p>
            <p><strong>Submitted Date:</strong> ${cells[5].textContent}</p>
            <p><strong>Document:</strong> ${cells[6].querySelector("button").dataset.document}</p>
        `;

        adminRemarks.value = "";
        verificationMessage.textContent = "";

        verificationModal.style.display = "flex";
    }

});

// Approve NGO
approveNGO.addEventListener("click", function() {

    if (!selectedRow) {
        return;
    }

    const confirmation = confirm(
        "Are you sure you want to approve this NGO?"
    );

    if (!confirmation) {
        return;
    }

    updateSelectedNGO("verified", "Approved");

});

// Reject NGO
rejectNGO.addEventListener("click", function() {

    if (!selectedRow) {
        return;
    }

    const remarks = adminRemarks.value.trim();

    if (remarks.length === 0) {
        verificationMessage.textContent =
            "Please enter a reason for rejecting this NGO.";
        return;
    }

    const confirmation = confirm(
        "Are you sure you want to reject this NGO?"
    );

    if (!confirmation) {
        return;
    }

    updateSelectedNGO("rejected", "Rejected");

});

// Update NGO verification status
function updateSelectedNGO(status, displayText) {

    const statusCell = selectedRow.querySelector("td:nth-child(8)");

    selectedRow.dataset.status = status;

    statusCell.innerHTML = "";

    const statusSpan = document.createElement("span");
    statusSpan.className = "status " + status;
    statusSpan.textContent = displayText;

    statusCell.appendChild(statusSpan);

    const actionCell = selectedRow.querySelector("td:nth-child(9)");

    actionCell.innerHTML =
        '<span class="reviewed-label">Reviewed</span>';

    verificationModal.style.display = "none";

    selectedRow = null;

    updateVerificationStatistics();
    filterVerificationRequests();

    alert("NGO verification status updated successfully.");
}

// Close modal
closeVerification.addEventListener("click", function() {

    verificationModal.style.display = "none";
    selectedRow = null;

});

// Close modal by clicking outside
verificationModal.addEventListener("click", function(event) {

    if (event.target === verificationModal) {
        verificationModal.style.display = "none";
        selectedRow = null;
    }

});

// Search and filter events
verificationSearch.addEventListener(
    "input",
    filterVerificationRequests
);

verificationStatusFilter.addEventListener(
    "change",
    filterVerificationRequests
);

// Initial setup
updateVerificationStatistics();
filterVerificationRequests();
