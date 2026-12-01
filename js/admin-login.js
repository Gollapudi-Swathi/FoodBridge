
const password = document.getElementById("password");
const togglePassword = document.getElementById("togglePassword");
const loginForm = document.getElementById("loginForm");

// Show and hide password
togglePassword.addEventListener("click", function () {

    if (password.type === "password") {
        password.type = "text";
        togglePassword.textContent = "Hide";
    } else {
        password.type = "password";
        togglePassword.textContent = "Show";
    }

});

// Admin login
loginForm.addEventListener("submit", function (event) {

    event.preventDefault();

    const email = document.getElementById("email").value.trim();
    const pass = password.value;

    if (email === "" || pass === "") {
        alert("Please enter your email and password.");
        return;
    }

    const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

    if (!emailPattern.test(email)) {
        alert("Please enter a valid email address.");
        return;
    }

    const loginData = {
        email: email,
        password: pass
    };

    fetch("http://localhost:8080/AdminService/adminLogin", {

        method: "POST",

        headers: {
            "Content-Type": "application/json"
        },

        body: JSON.stringify(loginData)

    })

    .then(function (response) {

        return response.json().then(function (data) {

            if (!response.ok) {
                throw new Error(data.message || "Invalid admin credentials.");
            }

            return data;

        });

    })

    .then(function (data) {

        // Debugging
        console.log("Admin login response:", data);
        console.log("Received token:", data.token ? "Token received" : "Token missing");

        if (data.status === "success" && data.role === "ADMIN") {

            if (!data.token) {
                throw new Error("Admin login response does not contain a token.");
            }

            sessionStorage.setItem("adminToken", data.token);
            sessionStorage.setItem("adminId", data.adminId);
            sessionStorage.setItem("adminName", data.fullName);
            sessionStorage.setItem("adminEmail", data.email);

            alert("Admin login successful!");

            window.location.href = "dashboard.html";

        } else {

            throw new Error("Administrator login failed.");

        }

    })

    .catch(function (error) {

        console.error("Admin login error:", error);
        alert(error.message || "Unable to connect to AdminService.");

    });

});
