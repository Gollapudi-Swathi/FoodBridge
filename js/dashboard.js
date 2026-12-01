
const token = sessionStorage.getItem("token");

document.addEventListener("DOMContentLoaded", function () {
    loadRecentDonations();
});

function loadRecentDonations() {

    fetch("http://localhost:8080/NGOService/viewDonations", {
        method: "GET",
        headers: {
            "Authorization": "Bearer " + token
        }
    })

    .then(response => {
        if (!response.ok) {
            throw new Error("Unable to load donations");
        }
        return response.json();
    })

    .then(donations => {

        const table = document.getElementById("recentDonations");

        table.innerHTML = "";

        if (donations.length === 0) {
            table.innerHTML = `
                <tr>
                    <td colspan="7">No donation records available.</td>
                </tr>
            `;
            return;
        }

        // Display only the latest 5 donations
        donations.slice(0, 5).forEach(donation => {

            const row = document.createElement("tr");

            row.innerHTML = `
                <td>#${donation.donationId}</td>
                <td>${donation.foodName}</td>
                <td>${donation.quantity} ${donation.unit}</td>
                <td>${donation.donorName || "Unknown Donor"}</td>
                <td>${donation.safeUntil
                    ? new Date(donation.safeUntil).toLocaleString("en-IN")
                    : "Not Available"}</td>
                <td>${donation.status}</td>
                <td>
                    <a href="available-donations.html">View</a>
                </td>
            `;

            table.appendChild(row);

        });

        document.getElementById("availableCount").textContent =
            donations.length;

    })

    .catch(error => {
        console.error("Dashboard Error:", error);

        document.getElementById("recentDonations").innerHTML = `
            <tr>
                <td colspan="7">Unable to load donations. Please try again.</td>
            </tr>
        `;
    });
}
