
// Get the form

const forgotForm = document.getElementById("forgotForm");


// Handle form submission

forgotForm.addEventListener("submit", function(event) {

    event.preventDefault();

    // Get email value

    const email = document.getElementById("email").value.trim();


    // Check email

    if (email === "") {

        alert("Please enter your registered email address.");

        return;

    }


    // Frontend demonstration only

    alert("Email submitted! Password reset functionality will be connected to the backend later.");

    forgotForm.reset();

});
