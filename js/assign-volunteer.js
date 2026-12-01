
const assignmentForm = document.getElementById("assignmentForm");

const donationId = document.getElementById("donationId");
const foodName = document.getElementById("foodName");
const quantity = document.getElementById("quantity");
const safeUntil = document.getElementById("safeUntil");

const pickupAddress = document.getElementById("pickupAddress");
const pickupDate = document.getElementById("pickupDate");
const pickupTime = document.getElementById("pickupTime");
const instructions = document.getElementById("instructions");

const volunteerList = document.getElementById("volunteerList");
const assignmentTableBody =
    document.getElementById("assignmentTableBody");

const token = sessionStorage.getItem("token");
const userId = sessionStorage.getItem("userId");

const NGO_URL = "http://localhost:8080/NGOService";
const VOLUNTEER_URL = "http://localhost:8080/VolunteerService";
const ASSIGNMENT_URL = "http://localhost:8080/AssignmentService";

let donations = [];
let volunteers = [];
let ngoId = null;


// Check login
if (!token || !userId) {
    alert("Please login again.");
    window.location.href = "../login.html";
}


// Common API request function
async function apiRequest(url, options = {}) {

    const response = await fetch(url, {

        ...options,

        headers: {
            "Authorization": "Bearer " + token,
            ...(options.headers || {})
        }

    });

    const responseText = await response.text();

    let result;

    try {
        result = JSON.parse(responseText);
    } catch (error) {
        throw new Error(
            "Server returned an invalid response. Check backend console."
        );
    }

    if (!response.ok || result.status === "error") {
        throw new Error(result.message || "Request failed.");
    }

    return result;
}


// Extract arrays from API response
function getArray(result) {

    if (Array.isArray(result)) return result;

    if (Array.isArray(result.donations))
        return result.donations;

    if (Array.isArray(result.acceptedDonations))
        return result.acceptedDonations;

    if (Array.isArray(result.volunteers))
        return result.volunteers;

    if (Array.isArray(result.data))
        return result.data;

    return [];
}


// Set minimum pickup date
function setMinimumPickupDate() {

    const today = new Date();

    const year = today.getFullYear();
    const month = String(today.getMonth() + 1).padStart(2, "0");
    const day = String(today.getDate()).padStart(2, "0");

    pickupDate.min = `${year}-${month}-${day}`;
}

setMinimumPickupDate();


// Load NGO profile
async function loadNGOProfile() {

    const result = await apiRequest(
        NGO_URL + "/ngoProfile"
    );

    const profile = result.ngo || result.profile || result;

    ngoId = profile.ngoId;

    if (!ngoId) {
        throw new Error("NGO ID was not found.");
    }
}


// Load accepted donations
async function loadDonations() {

    donationId.innerHTML =
        '<option value="">Loading donations...</option>';

    const result = await apiRequest(
        NGO_URL + "/acceptedDonations"
    );

    donations = getArray(result);

    donationId.innerHTML =
        '<option value="">Select Donation</option>';

    if (donations.length === 0) {

        donationId.innerHTML =
            '<option value="">No accepted donations available</option>';

        return;
    }

    donations.forEach(function(donation) {

        const option = document.createElement("option");

        option.value = donation.donationId;

        option.textContent =
            "#" + donation.donationId + " - " + donation.foodName;

        donationId.appendChild(option);

    });
}


// Load available volunteers
async function loadVolunteers() {

    volunteerList.innerHTML =
        "<p>Loading available volunteers...</p>";

    const result = await apiRequest(
        VOLUNTEER_URL + "/availableVolunteers"
    );

    volunteers = getArray(result);

    volunteerList.innerHTML = "";

    if (volunteers.length === 0) {

        volunteerList.innerHTML =
            "<p>No available volunteers found.</p>";

        return;
    }

    volunteers.forEach(function(volunteer) {

        const card = document.createElement("label");

        card.className = "volunteer-card";

        const radio = document.createElement("input");

        radio.type = "radio";
        radio.name = "volunteer";
        radio.value = volunteer.volunteerId;
        radio.required = true;

        const details = document.createElement("div");

        details.className = "volunteer-details";

        const name = document.createElement("h4");
        name.textContent = volunteer.fullName;

        const phone = document.createElement("p");
        phone.textContent = "📞 " + volunteer.phone;

        const city = document.createElement("p");
        city.textContent = "📍 " + volunteer.city;

        const area = document.createElement("p");

        area.textContent =
            "Service Area: " +
            (volunteer.serviceArea || "Not specified");

        const availability = document.createElement("span");

        availability.className = "volunteer-availability";
        availability.textContent = volunteer.availabilityStatus;

        details.appendChild(name);
        details.appendChild(phone);
        details.appendChild(city);
        details.appendChild(area);
        details.appendChild(availability);

        card.appendChild(radio);
        card.appendChild(details);

        volunteerList.appendChild(card);

    });
}


// Display selected donation details
donationId.addEventListener("change", function() {

    const selectedDonation = donations.find(function(donation) {

        return String(donation.donationId) === donationId.value;

    });

    if (selectedDonation) {

        foodName.value = selectedDonation.foodName || "";

        quantity.value =
            (selectedDonation.quantity || "") + " " +
            (selectedDonation.unit || "");

        safeUntil.value = selectedDonation.safeUntil || "";

    } else {

        foodName.value = "";
        quantity.value = "";
        safeUntil.value = "";

    }

});


// Convert database safety deadline into JavaScript Date
function getDeadline(value) {

    if (!value) return null;

    // Example:
    // 2026-11-04 21:46:29.0
    // becomes:
    // 2026-11-04T21:46:29.0

    const formattedValue = String(value).replace(" ", "T");

    const deadline = new Date(formattedValue);

    if (isNaN(deadline.getTime())) {
        return null;
    }

    return deadline;
}


// Submit assignment
assignmentForm.addEventListener("submit", async function(event) {

    event.preventDefault();

    const submitButton =
        assignmentForm.querySelector('button[type="submit"]');

    const selectedDonation = donations.find(function(donation) {

        return String(donation.donationId) === donationId.value;

    });

    const selectedVolunteer =
        document.querySelector('input[name="volunteer"]:checked');


    // Validate donation
    if (!selectedDonation) {
        alert("Please select a valid donation.");
        return;
    }


    // Validate volunteer
    if (!selectedVolunteer) {
        alert("Please select a volunteer.");
        return;
    }


    // Read pickup details
    const address = pickupAddress.value.trim();
    const selectedDate = pickupDate.value;
    const selectedTime = pickupTime.value;
    const instructionText = instructions.value.trim();


    // Validate required fields
    if (!address || !selectedDate || !selectedTime) {

        alert("Please complete all required pickup details.");

        return;
    }


    // Create pickup date and time
    const pickupDateTime = new Date(
        `${selectedDate}T${selectedTime}:00`
    );

    if (isNaN(pickupDateTime.getTime())) {

        alert("Please enter a valid pickup date and time.");

        return;
    }


    // Validate future pickup date and time
    if (pickupDateTime <= new Date()) {

        alert("Please select a future pickup date and time.");

        return;
    }


    // Validate food safety deadline
    const safetyDeadline = getDeadline(selectedDonation.safeUntil);

    if (!safetyDeadline) {

        alert("Food safety deadline is missing or invalid.");

        return;
    }


    // Pickup must happen before food safety deadline
    if (pickupDateTime >= safetyDeadline) {

        alert(
            "Pickup must be scheduled before the food safety deadline."
        );

        return;
    }


    // Prepare assignment data
    const params = new URLSearchParams();

    params.append("donationId", selectedDonation.donationId);
    params.append("ngoId", ngoId);
    params.append("volunteerId", selectedVolunteer.value);

    params.append("pickupAddress", address);
    params.append("pickupDate", selectedDate);
    params.append("pickupTime", selectedTime);
    params.append("instructions", instructionText);
    console.log("Assignment data:");
console.log("Donation ID:", selectedDonation.donationId);
console.log("NGO ID:", ngoId);
console.log("Volunteer ID:", selectedVolunteer.value);
console.log("Pickup Date:", selectedDate);
console.log("Pickup Time:", selectedTime);
console.log("Pickup Address:", address);


    try {

        submitButton.disabled = true;
        submitButton.textContent = "Assigning...";

        const result = await apiRequest(
            ASSIGNMENT_URL + "/assignVolunteer",
            {
                method: "POST",

                headers: {
                    "Content-Type":
                        "application/x-www-form-urlencoded"
                },

                body: params.toString()
            }
        );


        if (result.status === "success") {

            alert("Volunteer assigned successfully!");

            assignmentForm.reset();

            foodName.value = "";
            quantity.value = "";
            safeUntil.value = "";

            setMinimumPickupDate();

            // Refresh donations and available volunteers
            await Promise.all([
                loadDonations(),
                loadVolunteers()
            ]);

        } else {

            alert(result.message || "Assignment failed.");

        }

    } catch (error) {

        console.error("Assignment Error:", error);

        alert(error.message);

    } finally {

        submitButton.disabled = false;
        submitButton.textContent = "Assign Volunteer";

    }

});


// Initialize page
async function initializePage() {

    try {

        await loadNGOProfile();

        await Promise.all([
            loadDonations(),
            loadVolunteers()
        ]);

    } catch (error) {

        console.error("Page Loading Error:", error);

        donationId.innerHTML =
            '<option value="">Unable to load donations</option>';

        volunteerList.innerHTML =
            "<p>Unable to load volunteers. " +
            error.message + "</p>";

    }

}


// Start page
if (token && userId) {
    initializePage();
}
