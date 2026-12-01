
// Get password and button elements
const password = document.getElementById("password");
const togglePassword = document.getElementById("togglePassword");

// Show and Hide Password
togglePassword.addEventListener("click", function () {

    if (password.type === "password") {
        password.type = "text";
        togglePassword.textContent = "Hide";
    } else {
        password.type = "password";
        togglePassword.textContent = "Show";
    }

});


// Login Form Validation
const loginForm = document.getElementById("loginForm");

loginForm.addEventListener("submit", function (event) {

    event.preventDefault();

    // Get input values
    const email = document.getElementById("email").value.trim();
    const pass = password.value;

    // Check empty fields
    if (email === "" || pass === "") {
        alert("Please enter your email and password.");
        return;
    }

    // Check email format
    const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

    if (!emailPattern.test(email)) {
        alert("Please enter a valid email address.");
        return;
    }

    // Send login details to UserService
    const loginData = new URLSearchParams();

    loginData.append("email", email);
    loginData.append("password", pass);

    fetch("http://localhost:8080/UserService/login", {
        method: "POST",
        headers: {
            "Content-Type": "application/x-www-form-urlencoded"
        },
        body: loginData
    })

    .then(function (response) {

        return response.json().then(function (data) {

            if (!response.ok) {
                throw new Error(data.message);
            }

            return data;
        });

    })

    .then(function (data) {

        if (data.status === "success") {

            // Store JWT token
            sessionStorage.setItem("token", data.token);

            // Store user information
            sessionStorage.setItem("userId", data.userId);
            sessionStorage.setItem("fullName", data.fullName);
            sessionStorage.setItem("role", data.role);

            alert("Login successful!");

            // Redirect according to role
            if (data.role === "DONOR") {
                window.location.href = "donor/dashboard.html";
            }
            else if (data.role === "NGO") {
                window.location.href = "ngo/dashboard.html";
            }
            else if (data.role === "VOLUNTEER") {
                window.location.href = "volunteer/dashboard.html";
            }

        }

    })

    .catch(function (error) {

        console.error("Login error:", error);
        alert(error.message || "Unable to connect to the server.");

    });

});
