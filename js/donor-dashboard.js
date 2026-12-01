
document.addEventListener("DOMContentLoaded", function () {

    // 1. Get logged-in user details
    const token = sessionStorage.getItem("token");
    const userId = sessionStorage.getItem("userId");
    const fullName = sessionStorage.getItem("fullName");
    const role = sessionStorage.getItem("role");

    // 2. Check login
    if (!token || !userId || role !== "DONOR") {
        window.location.href = "../login.html";
        return;
    }

    // 3. Display donor name
    document.getElementById("donorName").textContent =
        fullName || "Donor";

    // 4. Load donation records
    loadDashboardDonations(token);

    // 5. Logout
    document.getElementById("logoutLink").addEventListener("click", function () {

        sessionStorage.clear();
        window.location.href = "../login.html";

    });

});


// Fetch donations from DonationService
function loadDashboardDonations(token) {

    fetch("http://localhost:8080/DonationService/viewDonations", {

        method: "GET",

        headers: {
            "Authorization": "Bearer " + token
        }

    })

    .then(function (response) {

        if (response.status === 401) {
            sessionStorage.clear();
            window.location.href = "../login.html";
            throw new Error("Session expired. Please login again.");
        }

        if (!response.ok) {
            throw new Error("Unable to load dashboard donations.");
        }

        return response.json();

    })

    .then(function (data) {

        if (!Array.isArray(data)) {
            throw new Error("Invalid donation data.");
        }

        // Display statistics
        displayDashboardStatistics(data);

        // Display recent donations
        displayRecentDonations(data);

    })

    .catch(function (error) {

        console.error("Dashboard error:", error);

    });

}


// Display donation statistics
function displayDashboardStatistics(donations) {

    document.getElementById("totalDonations").textContent =
        donations.length;

    document.getElementById("pendingDonations").textContent =
        donations.filter(d => d.status === "PENDING").length;

    document.getElementById("acceptedDonations").textContent =
        donations.filter(d => d.status === "ACCEPTED").length;

    document.getElementById("completedDonations").textContent =
        donations.filter(d => d.status === "COMPLETED").length;

}


// Display recent donations
function displayRecentDonations(donations) {

    const tbody = document.getElementById("recentDonationsBody");

    tbody.innerHTML = "";

    // Show latest donations first
    const recentDonations = donations.slice().reverse().slice(0, 5);

    if (recentDonations.length === 0) {

        const row = document.createElement("tr");
        const cell = document.createElement("td");

        cell.colSpan = 5;
        cell.textContent = "No donations available.";

        row.appendChild(cell);
        tbody.appendChild(row);

        return;
    }

    recentDonations.forEach(function (donation) {

        const row = document.createElement("tr");

        const values = [
            "#" + donation.donationId,
            donation.foodName,
            donation.quantity + " " + donation.unit,
            donation.submittedDate || "-",
            donation.status
        ];

        values.forEach(function (value, index) {

            const cell = document.createElement("td");

            if (index === 4) {

                const status = document.createElement("span");

                status.className = "status " +
                    donation.status.toLowerCase().replace(/_/g, "-");

                status.textContent = donation.status;

                cell.appendChild(status);

            } else {

                cell.textContent = value;

            }

            row.appendChild(cell);

        });

        tbody.appendChild(row);

    });

}
