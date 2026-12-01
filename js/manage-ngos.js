
const GET_NGOS_URL =
    "http://localhost:8080/AdminService/manageNGOs";

const UPDATE_NGO_URL =
    "http://localhost:8080/AdminService/updateNGOStatus";

const ngoSearch = document.getElementById("ngoSearch");
const ngoStatusFilter = document.getElementById("ngoStatusFilter");

const ngoTableBody = document.getElementById("ngoTableBody");
const noNGOs = document.getElementById("noNGOs");
const loadingMessage = document.getElementById("loadingMessage");
const errorMessage = document.getElementById("errorMessage");

let ngoList = [];

const token = sessionStorage.getItem("adminToken");

// Check Admin login
if (!token) {
    window.location.href = "login.html";
}

// Load NGOs from backend
async function loadNGOs() {

    loadingMessage.style.display = "block";
    errorMessage.style.display = "none";

    try {

        const response = await fetch(GET_NGOS_URL, {
            method: "GET",
            headers: {
                "Authorization": "Bearer " + token
            }
        });

        const data = await response.json();

        if (!response.ok || data.status !== "success") {
            throw new Error(data.message || "Unable to load NGOs");
        }

        ngoList = data.ngos || [];

        updateStatistics();
        displayNGOs();

    } catch (error) {

        console.error("NGO loading error:", error);

        errorMessage.textContent = error.message;
        errorMessage.style.display = "block";

    } finally {

        loadingMessage.style.display = "none";
    }
}

// Update statistics
function updateStatistics() {

    const total = ngoList.length;

    const active = ngoList.filter(
        ngo => ngo.accountStatus === "ACTIVE"
    ).length;

    const inactive = ngoList.filter(
        ngo => ngo.accountStatus === "INACTIVE"
    ).length;

    document.getElementById("totalNGOs").textContent = total;
    document.getElementById("activeNGOs").textContent = active;
    document.getElementById("inactiveNGOs").textContent = inactive;
}

// Display NGOs dynamically
function displayNGOs() {

    const searchValue = ngoSearch.value.trim().toLowerCase();
    const statusValue = ngoStatusFilter.value;

    ngoTableBody.innerHTML = "";

    const filteredNGOs = ngoList.filter(ngo => {

        const matchesSearch =
            (ngo.fullName || "").toLowerCase().includes(searchValue) ||
            (ngo.email || "").toLowerCase().includes(searchValue) ||
            (ngo.phone || "").toLowerCase().includes(searchValue);

        const matchesStatus =
            statusValue === "ALL" ||
            ngo.accountStatus === statusValue;

        return matchesSearch && matchesStatus;
    });

    noNGOs.style.display =
        filteredNGOs.length === 0 ? "block" : "none";

    filteredNGOs.forEach(ngo => {

        const row = document.createElement("tr");

        const status = ngo.accountStatus || "INACTIVE";

        const formattedDate = ngo.createdAt
            ? new Date(ngo.createdAt).toLocaleDateString()
            : "N/A";

        row.innerHTML = `
            <td>${escapeHTML(ngo.userId)}</td>
            <td>${escapeHTML(ngo.fullName)}</td>
            <td>${escapeHTML(ngo.email)}</td>
            <td>${escapeHTML(ngo.phone)}</td>
            <td>${escapeHTML(formattedDate)}</td>
            <td>
                <span class="status ${status.toLowerCase()}">
                    ${escapeHTML(status)}
                </span>
            </td>
            <td>
                <button
                    class="ngo-status-btn ${
                        status === "ACTIVE"
                            ? "deactivate-btn"
                            : "activate-btn"
                    }"
                    data-user-id="${Number(ngo.userId)}"
                    data-status="${status}">
                    ${status === "ACTIVE" ? "Deactivate" : "Activate"}
                </button>
            </td>
        `;

        ngoTableBody.appendChild(row);
    });
}

// Update NGO account status in database
async function updateNGOStatus(userId, newStatus, button) {

    const action = newStatus === "ACTIVE"
        ? "activate"
        : "deactivate";

    if (!confirm(`Are you sure you want to ${action} this NGO?`)) {
        return;
    }

    button.disabled = true;

    try {

        const response = await fetch(UPDATE_NGO_URL, {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "Authorization": "Bearer " + token
            },
            body: JSON.stringify({
                userId: userId,
                status: newStatus
            })
        });

        const data = await response.json();

        if (!response.ok || data.status !== "success") {
            throw new Error(data.message || "Unable to update NGO status");
        }

        alert(data.message);

        await loadNGOs();

    } catch (error) {

        console.error("NGO status update error:", error);
        alert(error.message);

        button.disabled = false;
    }
}

// Table button event
ngoTableBody.addEventListener("click", function(event) {

    const button = event.target.closest(".ngo-status-btn");

    if (!button) {
        return;
    }

    const userId = Number(button.dataset.userId);

    const currentStatus = button.dataset.status;

    const newStatus = currentStatus === "ACTIVE"
        ? "INACTIVE"
        : "ACTIVE";

    updateNGOStatus(userId, newStatus, button);
});

// Search and filter events
ngoSearch.addEventListener("input", displayNGOs);

ngoStatusFilter.addEventListener("change", displayNGOs);

// Escape HTML to prevent unsafe HTML injection
function escapeHTML(value) {

    return String(value ?? "").replace(/[&<>"']/g, character => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#039;"
    })[character]);
}

// Logout
document.getElementById("logoutLink").addEventListener("click", function(event) {

    event.preventDefault();

    sessionStorage.removeItem("adminToken");
    sessionStorage.removeItem("adminName");
    sessionStorage.removeItem("adminEmail");

    window.location.href = "login.html";
});

// Initial page load
loadNGOs();
