
const ngoProfileForm = document.getElementById("ngoProfileForm");

const organizationName = document.getElementById("organizationName");
const registrationNumber = document.getElementById("registrationNumber");
const contactPerson = document.getElementById("contactPerson");
const phone = document.getElementById("phone");

const address = document.getElementById("address");
const city = document.getElementById("city");
const state = document.getElementById("state");
const pincode = document.getElementById("pincode");

const API_URL = "http://localhost:8080/NGOService/ngoProfile";

const token = sessionStorage.getItem("token");

// Check login
if (!token) {
    alert("Please login first.");
    window.location.href = "../login.html";
}

// Load profile when page opens
document.addEventListener("DOMContentLoaded", function () {
    if (token) {
        loadNGOProfile();
    }
});

// GET NGO profile
async function loadNGOProfile() {

    try {

        const response = await fetch(API_URL, {
            method: "GET",
            headers: {
                "Authorization": "Bearer " + token
            }
        });

        const data = await response.json();

        if (response.ok) {

            // Fill form with database details
            organizationName.value = data.organizationName || "";
            registrationNumber.value = data.registrationNumber || "";
            contactPerson.value = data.contactPerson || "";
            phone.value = data.phone || "";

            address.value = data.address || "";
            city.value = data.city || "";
            state.value = data.state || "";
            pincode.value = data.pincode || "";

            // Display NGO name
            document.getElementById("ngoName").textContent =
                data.organizationName || "NGO Profile";

            // Display verification status
            const status = data.verificationStatus || "PENDING";

            document.getElementById("ngoVerificationStatus").textContent =
                status;

            document.getElementById("verificationMessage").textContent =
                "Your organization's verification status is " + status + ".";

            const badge = document.getElementById("verificationBadge");

            if (badge) {
                badge.textContent = status;
            }

        } else if (response.status === 404) {

            console.log("No NGO profile found. Please register your profile.");

        } else {

            console.log(data.message || "Unable to load NGO profile.");

        }

    } catch (error) {

        console.error("Profile loading error:", error);

        alert("Unable to connect to NGOService.");

    }
}


// POST NGO profile
ngoProfileForm.addEventListener("submit", async function (event) {

    event.preventDefault();

    const nameValue = organizationName.value.trim();
    const registrationValue = registrationNumber.value.trim();
    const contactValue = contactPerson.value.trim();
    const phoneValue = phone.value.trim();

    const addressValue = address.value.trim();
    const cityValue = city.value.trim();
    const stateValue = state.value.trim();
    const pincodeValue = pincode.value.trim();


    // Organization name validation
    if (nameValue.length < 3) {

        alert("Organization name must contain at least 3 characters.");
        organizationName.focus();
        return;

    }


    // Contact person validation
    if (contactValue.length < 3) {

        alert("Enter a valid contact person name.");
        contactPerson.focus();
        return;

    }


    // Phone validation
    if (!/^[6-9][0-9]{9}$/.test(phoneValue)) {

        alert("Enter a valid 10-digit Indian mobile number.");
        phone.focus();
        return;

    }


    // Pincode validation
    if (!/^[0-9]{6}$/.test(pincodeValue)) {

        alert("Pincode must contain exactly 6 digits.");
        pincode.focus();
        return;

    }


    // Address validation
    if (!addressValue || !cityValue || !stateValue) {

        alert("Please complete your organization address.");
        return;

    }


    // Prepare servlet parameters
    const formData = new URLSearchParams();

    formData.append("organizationName", nameValue);
    formData.append("registrationNumber", registrationValue);
    formData.append("contactPerson", contactValue);
    formData.append("phone", phoneValue);

    formData.append("address", addressValue);
    formData.append("city", cityValue);
    formData.append("state", stateValue);
    formData.append("pincode", pincodeValue);


    try {

        const response = await fetch(API_URL, {

            method: "POST",

            headers: {
                "Authorization": "Bearer " + token,
                "Content-Type": "application/x-www-form-urlencoded"
            },

            body: formData.toString()

        });

        const data = await response.json();

        if (response.ok) {

            alert(data.message || "NGO profile saved successfully!");

            await loadNGOProfile();

        } else {

            alert(data.message || "Unable to save NGO profile.");

        }

    } catch (error) {

        console.error("NGO profile error:", error);

        alert("Unable to connect to NGOService.");

    }

});
