
const contactForm = document.getElementById("contactForm");

contactForm.addEventListener("submit", function(event) {

    // Prevent the browser from reloading the page
    event.preventDefault();

    // Get form values
    const name = document.getElementById("name").value.trim();

    const email = document.getElementById("email").value.trim();

    const subject = document.getElementById("subject").value;

    const message = document.getElementById("message").value.trim();


    // Validate the fields
    if (
        name === "" ||
        email === "" ||
        subject === "" ||
        message === ""
    ) {

        alert("Please fill in all the fields.");

        return;

    }


    // Frontend demonstration only
    alert("Thank you, " + name + "! Your message has been validated. Backend submission will be connected later.");

    // Clear the form
    contactForm.reset();

});
