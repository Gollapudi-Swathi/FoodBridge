
const donationSearch = document.getElementById("donationSearch");
const foodTypeFilter = document.getElementById("foodTypeFilter");
const donationStatusFilter = document.getElementById("donationStatusFilter");

const donationTable = document.getElementById("adminDonationTable");
const noDonations = document.getElementById("noDonations");

const donationRows = Array.from(
    donationTable.querySelectorAll("tbody tr")
);

// Search and filter donations
function filterDonations() {

    const searchValue = donationSearch.value.toLowerCase();
    const typeValue = foodTypeFilter.value;
    const statusValue = donationStatusFilter.value;

    let visibleCount = 0;

    donationRows.forEach(row => {

        const rowText = row.innerText.toLowerCase();

        const foodType = row.dataset.type;
        const status = row.dataset.status;

        const matchesSearch = rowText.includes(searchValue);

        const matchesType =
            typeValue === "all" || foodType === typeValue;

        const matchesStatus =
            statusValue === "all" || status === statusValue;

        if (matchesSearch && matchesType && matchesStatus) {
            row.style.display = "";
            visibleCount++;
        } else {
            row.style.display = "none";
        }

    });

    noDonations.style.display =
        visibleCount === 0 ? "block" : "none";
}

// Update statistics
function updateDonationStatistics() {

    let pending = 0;
    let inProgress = 0;
    let completed = 0;

    donationRows.forEach(row => {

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

    document.getElementById("totalDonations").textContent =
        donationRows.length;

    document.getElementById("pendingDonations").textContent =
        pending;

    document.getElementById("inProgressDonations").textContent =
        inProgress;

    document.getElementById("completedDonations").textContent =
        completed;
}

// Search event
donationSearch.addEventListener("input", filterDonations);

// Food type filter
foodTypeFilter.addEventListener("change", filterDonations);

// Donation status filter
donationStatusFilter.addEventListener("change", filterDonations);

// View donation details
donationTable.addEventListener("click", function(event) {

    if (!event.target.classList.contains("donation-view-btn")) {
        return;
    }

    const row = event.target.closest("tr");
    const cells = row.querySelectorAll("td");

    alert(
        "Donation Details\n\n" +
        "Donation ID: " + cells[0].textContent + "\n" +
        "Food Name: " + cells[1].textContent + "\n" +
        "Food Type: " + cells[2].textContent + "\n" +
        "Donor: " + cells[3].textContent + "\n" +
        "Quantity: " + cells[4].textContent + "\n" +
        "City: " + cells[5].textContent + "\n" +
        "Safe Until: " + cells[6].textContent + "\n" +
        "Status: " + cells[7].innerText
    );

});

// Initial page setup
updateDonationStatistics();
filterDonations();
