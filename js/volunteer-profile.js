
const profileForm = document.getElementById("volunteerProfileForm");
const profileMessage = document.getElementById("profileMessage");

const token = sessionStorage.getItem("token");

const API_URL =
    "http://localhost:8080/VolunteerService/volunteerProfile";


// Check login
if (!token) {
    alert("Please login again.");
    window.location.href = "../login.html";
}


// Display message
function showMessage(message, success = false) {
    profileMessage.style.color = success ? "#285c37" : "#b42318";
    profileMessage.textContent = message;
}


// API request
async function apiRequest(options = {}) {

    const response = await fetch(API_URL, {
        ...options,

        headers: {
            "Authorization": "Bearer " + token,
            ...(options.headers || {})
        }
    });

    const result = await response.json();

    if (!response.ok || result.status === "error") {
        throw new Error(result.message || "Request failed.");
    }

    return result;
}


// Update profile heading and initials
function updateProfileDisplay(name) {

    const initials = name.trim()
        .split(/\s+/)
        .map(word => word.charAt(0))
        .join("")
        .substring(0, 2)
        .toUpperCase();

    document.getElementById("displayName").textContent = name;
    document.getElementById("headerName").textContent = name;

    document.getElementById("profileAvatar").textContent =
        initials || "V";

    document.getElementById("profileInitials").textContent =
        initials || "V";
}


// Load saved profile
async function loadProfile() {

    try {

        const result = await apiRequest();

        if (!result.profileExists) {

            document.getElementById("fullName").value =
                sessionStorage.getItem("fullName") || "";

            document.getElementById("email").readOnly = false;

            document.getElementById("profileStatus").textContent =
                "● New Volunteer";

            updateProfileDisplay(
                document.getElementById("fullName").value || "Volunteer"
            );

            showMessage(
                "Please complete your volunteer profile.",
                true
            );

            return;
        }

        // Fill existing profile details
        document.getElementById("fullName").value =
            result.fullName || "";

        document.getElementById("email").value =
            result.email || "";

        document.getElementById("email").readOnly = true;

        document.getElementById("phone").value =
            result.phone || "";

        document.getElementById("address").value =
            result.address || "";

        document.getElementById("city").value =
            result.city || "";

        document.getElementById("state").value =
            result.state || "";

        document.getElementById("pincode").value =
            result.pincode || "";

        document.getElementById("serviceArea").value =
            result.serviceArea || "";

        document.getElementById("dateOfBirth").value =
            result.dateOfBirth || "";

        document.getElementById("skills").value =
            result.skills || "";

        document.getElementById("volunteerDays").value =
            result.preferredDays || "";

        document.getElementById("experience").value =
            result.experience || "";

        document.getElementById("availability").value =
            result.availabilityStatus || "AVAILABLE";

        updateProfileDisplay(result.fullName || "Volunteer");

        document.getElementById("profileStatus").textContent =
            result.availabilityStatus === "AVAILABLE"
                ? "● Active Volunteer"
                : "● Currently Unavailable";

        showMessage("Profile details loaded successfully.", true);

    } catch (error) {

        console.error("Profile Loading Error:", error);
        showMessage(error.message);

    }
}


// Save profile
profileForm.addEventListener("submit", async function(event) {

    event.preventDefault();

    const name = document.getElementById("fullName").value.trim();
    const email = document.getElementById("email").value.trim();
    const phone = document.getElementById("phone").value.trim();

    const city = document.getElementById("city").value.trim();
    const state = document.getElementById("state").value.trim();
    const pincode = document.getElementById("pincode").value.trim();

    const serviceArea =
        document.getElementById("serviceArea").value.trim();

    const password =
        document.getElementById("newPassword").value;

    const confirmPassword =
        document.getElementById("confirmPassword").value;


    // Name validation
    if (name.length < 3) {
        showMessage("Enter a valid full name.");
        return;
    }

    // Email validation
    const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

    if (!emailPattern.test(email)) {
        showMessage("Enter a valid email address.");
        return;
    }

    // Phone validation
    if (!/^[6-9]\d{9}$/.test(phone)) {
        showMessage("Enter a valid 10-digit Indian mobile number.");
        return;
    }

    // Address validation
    if (city.length < 2 || state.length < 2) {
        showMessage("Enter a valid city and state.");
        return;
    }

    // Pincode validation
    if (!/^\d{6}$/.test(pincode)) {
        showMessage("Enter a valid 6-digit pincode.");
        return;
    }

    // Service area validation
    if (serviceArea.length < 2) {
        showMessage("Enter your preferred service area.");
        return;
    }

    // Password fields are not connected to this endpoint
    if (password !== "" || confirmPassword !== "") {

        if (password.length < 8) {
            showMessage("New password must contain at least 8 characters.");
            return;
        }

        if (password !== confirmPassword) {
            showMessage("Passwords do not match.");
            return;
        }

        showMessage(
            "Password change is not connected yet. Leave these fields empty when saving your profile."
        );

        return;
    }

    // Prepare profile data
    const params = new URLSearchParams();

    params.append("fullName", name);
    params.append("email", email);
    params.append("phone", phone);

    params.append(
        "address",
        document.getElementById("address").value.trim()
    );

    params.append("city", city);
    params.append("state", state);
    params.append("pincode", pincode);
    params.append("serviceArea", serviceArea);

    params.append(
        "dateOfBirth",
        document.getElementById("dateOfBirth").value
    );

    params.append(
        "skills",
        document.getElementById("skills").value
    );

    params.append(
        "preferredDays",
        document.getElementById("volunteerDays").value
    );

    params.append(
        "experience",
        document.getElementById("experience").value
    );

    params.append(
        "availabilityStatus",
        document.getElementById("availability").value
    );


    try {

        const result = await apiRequest({

            method: "POST",

            headers: {
                "Content-Type":
                    "application/x-www-form-urlencoded"
            },

            body: params.toString()

        });

        if (result.status === "success") {

            updateProfileDisplay(name);

            document.getElementById("email").readOnly = true;

            document.getElementById("profileStatus").textContent =
                document.getElementById("availability").value === "AVAILABLE"
                    ? "● Active Volunteer"
                    : "● Currently Unavailable";

            showMessage(
                "Volunteer profile saved successfully!",
                true
            );

            // Reload the saved database values
            await loadProfile();

        }

    } catch (error) {

        console.error("Profile Saving Error:", error);
        showMessage(error.message);

    }

});


// Reset and reload saved data
profileForm.addEventListener("reset", function() {

    setTimeout(function() {
        loadProfile();
    }, 0);

});


// Load profile when page opens
if (token) {
    loadProfile();
}
