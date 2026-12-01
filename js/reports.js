
const reportSearch = document.getElementById("reportSearch");
const reportStatusFilter = document.getElementById("reportStatusFilter");

const reportTable = document.getElementById("reportTable");
const noReportRecords = document.getElementById("noReportRecords");

const reportRows = Array.from(
    reportTable.querySelectorAll("tbody tr")
);

// Search and filter report records
function filterReportRecords() {

    const searchValue = reportSearch.value.toLowerCase();
    const statusValue = reportStatusFilter.value;

    let visibleCount = 0;

    reportRows.forEach(row => {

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

    noReportRecords.style.display =
        visibleCount === 0 ? "block" : "none";
}

// Calculate donation status statistics from the sample table
function updateReportStatistics() {

    let pending = 0;
    let inProgress = 0;
    let completed = 0;

    reportRows.forEach(row => {

        const status = row.dataset.status;

        if (status === "pending") {
            pending++;
        }

        if (
            status === "accepted" ||
            status === "assigned" ||
            status === "picked-up"
        ) {
            inProgress++;
        }

        if (status === "completed") {
            completed++;
        }

    });

    document.getElementById("reportPending").textContent = pending;
    document.getElementById("reportInProgress").textContent = inProgress;
    document.getElementById("reportCompleted").textContent = completed;

    const total = reportRows.length;

    if (total > 0) {

        document.getElementById("pendingBar").style.width =
            (pending / total * 100) + "%";

        document.getElementById("progressBar").style.width =
            (inProgress / total * 100) + "%";

        document.getElementById("completedBar").style.width =
            (completed / total * 100) + "%";
    }

}

// Print report
document.getElementById("printReportBtn").addEventListener(
    "click",
    function() {

        window.print();

    }
);

// Search event
reportSearch.addEventListener("input", filterReportRecords);

// Status filter event
reportStatusFilter.addEventListener("change", filterReportRecords);

// Initial setup
updateReportStatistics();
filterReportRecords();
