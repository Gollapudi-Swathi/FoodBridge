
const ADMIN_DASHBOARD_URL =
    "http://localhost:8080/AdminService/adminDashboard";

document.addEventListener("DOMContentLoaded", function () {

    loadAdminDashboard();

    const logoutLink = document.getElementById("logoutLink");

    logoutLink.addEventListener("click", function () {
        sessionStorage.removeItem("adminToken");
        sessionStorage.removeItem("token");
        localStorage.removeItem("adminToken");
        localStorage.removeItem("token");
    });

});

async function loadAdminDashboard() {

    const token =
        sessionStorage.getItem("adminToken") ||
        localStorage.getItem("adminToken") ||
        sessionStorage.getItem("token") ||
        localStorage.getItem("token");

    const activityBody =
        document.getElementById("recentActivityBody");

    if (!token) {
        activityBody.innerHTML = `
            <tr>
                <td colspan="5">Please log in as an administrator.</td>
            </tr>
        `;
        return;
    }

    try {

        const response = await fetch(ADMIN_DASHBOARD_URL, {
            method: "GET",
            headers: {
                "Authorization": "Bearer " + token,
                "Content-Type": "application/json"
            }
        });

        const data = await response.json();

        if (!response.ok || data.status !== "success") {
            throw new Error(data.message || "Unable to load dashboard.");
        }

        displayStatistics(data.stats);
        displayRecentActivities(data.activities || []);

    } catch (error) {

        console.error("Admin dashboard error:", error);

        activityBody.innerHTML = `
            <tr>
                <td colspan="5">Unable to load platform activities.</td>
            </tr>
        `;
    }
}

function displayStatistics(stats) {

    if (!stats) {
        throw new Error("Dashboard statistics are missing.");
    }

    document.getElementById("totalUsers").textContent =
        stats.totalUsers ?? 0;

    document.getElementById("totalDonors").textContent =
        stats.totalDonors ?? 0;

    document.getElementById("totalNGOs").textContent =
        stats.totalNGOs ?? 0;

    document.getElementById("totalVolunteers").textContent =
        stats.totalVolunteers ?? 0;

    document.getElementById("totalDonations").textContent =
        stats.totalDonations ?? 0;

    document.getElementById("pendingDonations").textContent =
        stats.pendingDonations ?? 0;

    document.getElementById("inProgressDonations").textContent =
        stats.inProgressDonations ?? 0;

    document.getElementById("completedDonations").textContent =
        stats.completedDonations ?? 0;
}

function displayRecentActivities(activities) {

    const activityBody =
        document.getElementById("recentActivityBody");

    activityBody.innerHTML = "";

    if (!activities.length) {

        activityBody.innerHTML = `
            <tr>
                <td colspan="5">No recent activities found.</td>
            </tr>
        `;

        return;
    }

    activities.forEach(activity => {

        const row = document.createElement("tr");

        const values = [
            activity.activityId,
            activity.activity,
            activity.user,
            formatActivityDate(activity.date),
            activity.status
        ];

        values.forEach((value, index) => {

            const cell = document.createElement("td");

            if (index === 4) {

                const status = document.createElement("span");
                status.className =
                    "status " + getStatusClass(value);

                status.textContent = value || "Unknown";

                cell.appendChild(status);

            } else {

                cell.textContent = value ?? "-";

            }

            row.appendChild(cell);

        });

        activityBody.appendChild(row);

    });
}

function formatActivityDate(dateValue) {

    if (!dateValue) {
        return "-";
    }

    const date = new Date(dateValue);

    if (isNaN(date.getTime())) {
        return dateValue;
    }

    return date.toLocaleDateString("en-IN", {
        day: "2-digit",
        month: "short",
        year: "numeric"
    });
}

function getStatusClass(status) {

    const normalizedStatus =
        String(status || "").toLowerCase();

    if (normalizedStatus.includes("pending")) {
        return "pending";
    }

    if (
        normalizedStatus.includes("completed") ||
        normalizedStatus.includes("verified") ||
        normalizedStatus.includes("active")
    ) {
        return "completed";
    }

    if (
        normalizedStatus.includes("progress") ||
        normalizedStatus.includes("assigned")
    ) {
        return "accepted";
    }

    return "";
}
