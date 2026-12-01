
// Get the role selection element
const role = document.getElementById("role");

// Get role-specific sections
const donorFields = document.getElementById("donorFields");
const ngoFields = document.getElementById("ngoFields");
const volunteerFields = document.getElementById("volunteerFields");

// Display fields based on selected role
role.addEventListener("change", function () {

    // Hide all role sections
    donorFields.hidden = true;
    ngoFields.hidden = true;
    volunteerFields.hidden = true;

    // Remove required validation from hidden fields
    document.querySelectorAll(".role-fields input, .role-fields select")
        .forEach(field => field.required = false);

    // Select the required section
    let selectedSection = null;

    if (role.value === "DONOR") {
        donorFields.hidden = false;
        selectedSection = donorFields;

    } else if (role.value === "NGO") {
        ngoFields.hidden = false;
        selectedSection = ngoFields;

    } else if (role.value === "VOLUNTEER") {
        volunteerFields.hidden = false;
        selectedSection = volunteerFields;
    }

    // Make selected fields required
    if (selectedSection) {
        selectedSection.querySelectorAll("input, select")
            .forEach(field => {
                field.required = field.id !== "donorOrganization";
            });
    }

});

// Registration form validation
const form = document.getElementById("registerForm");

form.addEventListener("submit", function (event) {

    const password = document.getElementById("password").value;
    const confirmPassword =
        document.getElementById("confirmPassword").value;

    // Check password length
    if (password.length < 8) {
        event.preventDefault();
        alert("Password must contain at least 8 characters.");
        return;
    }

    // Check password matching
    if (password !== confirmPassword) {
        event.preventDefault();
        alert("Passwords do not match!");
        return;
    }

    // If validation is successful,
    // allow the form to submit to RegisterServlet.

});
