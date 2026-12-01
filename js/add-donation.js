
const donationForm = document.getElementById("donationForm");

// Check whether the form exists
if (donationForm) {

    donationForm.addEventListener("submit", async function (event) {

        event.preventDefault();

        // 1. Get form values using their name attributes
        const foodName = donationForm.elements["foodName"].value.trim();
        const foodType = donationForm.elements["foodType"].value;
        const quantityValue = donationForm.elements["quantity"].value;
        const unit = donationForm.elements["unit"].value;
        const description = donationForm.elements["description"].value.trim();

        const preparedAt = donationForm.elements["preparedAt"].value;
        const safeUntil = donationForm.elements["safeUntil"].value;
        const storageType = donationForm.elements["storageType"].value;
        const packagingStatus = donationForm.elements["packagingStatus"].value.trim();

        const address = donationForm.elements["address"].value.trim();
        const city = donationForm.elements["city"].value.trim();
        const pincode = donationForm.elements["pincode"].value.trim();
        const availableFrom = donationForm.elements["availableFrom"].value;
        const availableUntil = donationForm.elements["availableUntil"].value;

        const instructions = donationForm.elements["instructions"].value.trim();

        // 2. Validate food information
        if (!foodName) {
            alert("Food name is required.");
            return;
        }

        if (!foodType || !quantityValue || !unit || !description) {
            alert("Please fill all required food information.");
            return;
        }

        const quantity = Number(quantityValue);

        if (!Number.isFinite(quantity) || quantity <= 0) {
            alert("Please enter a valid quantity.");
            return;
        }

        // 3. Validate food safety information
        if (!preparedAt || !safeUntil || !storageType || !packagingStatus) {
            alert("Please fill all food safety information.");
            return;
        }

        if (new Date(safeUntil) <= new Date(preparedAt)) {
            alert("Safe-consumption deadline must be after preparation time.");
            return;
        }

        // 4. Validate pickup information
        if (!address || !city || !pincode || !availableFrom || !availableUntil) {
            alert("Please fill all required pickup information.");
            return;
        }

        if (!/^\d{6}$/.test(pincode)) {
            alert("Please enter a valid 6-digit pincode.");
            return;
        }

        if (new Date(availableUntil) <= new Date(availableFrom)) {
            alert("Pickup end time must be after pickup start time.");
            return;
        }

        if (new Date(availableUntil) > new Date(safeUntil)) {
            alert("Pickup must finish before the food safety deadline.");
            return;
        }

        // 5. Check login token
        const token = sessionStorage.getItem("token");

        if (!token) {
            alert("Your session has expired. Please login again.");
            window.location.href = "../login.html";
            return;
        }

        // 6. Collect all form data
        const formData = new FormData(donationForm);

        // Debug: Check what is being sent
        console.log("Food Name:", formData.get("foodName"));
        console.log("Food Type:", formData.get("foodType"));
        console.log("Quantity:", formData.get("quantity"));

        // 7. Submit donation to Java Servlet
        try {

            const response = await fetch(
                "http://localhost:8080/DonationService/addDonation",
                {
                    method: "POST",

                    headers: {
                        "Authorization": "Bearer " + token
                    },

                    body: formData
                }
            );

            const responseText = await response.text();

            let result;

            try {
                result = JSON.parse(responseText);
            } catch (error) {
                console.error("Invalid server response:", responseText);
                alert("Server returned an invalid response. Check the servlet.");
                return;
            }

            // 8. Check server response
            if (response.ok && result.status === "success") {

                alert("Food donation submitted successfully!");

                donationForm.reset();

                window.location.href = "my-donations.html";

            } else {

                alert(result.message || "Unable to submit donation.");

                console.error("Server error:", result);
            }

        } catch (error) {

            console.error("Submission error:", error);

            alert("Unable to connect to the server. Please check whether Tomcat is running.");

        }

    });

    // 9. Update minimum safe-until date
    const preparedAtInput = donationForm.elements["preparedAt"];
    const safeUntilInput = donationForm.elements["safeUntil"];

    preparedAtInput.addEventListener("change", function () {

        safeUntilInput.min = preparedAtInput.value;

        if (
            safeUntilInput.value &&
            safeUntilInput.value <= preparedAtInput.value
        ) {
            safeUntilInput.value = "";
        }

    });

    // 10. Update pickup end date
    const availableFromInput = donationForm.elements["availableFrom"];
    const availableUntilInput = donationForm.elements["availableUntil"];

    availableFromInput.addEventListener("change", function () {

        availableUntilInput.min = availableFromInput.value;

        if (
            availableUntilInput.value &&
            availableUntilInput.value <= availableFromInput.value
        ) {
            availableUntilInput.value = "";
        }

    });

    // 11. Pickup must finish before safe-until deadline
    safeUntilInput.addEventListener("change", function () {

        availableUntilInput.max = safeUntilInput.value;

        if (
            availableUntilInput.value &&
            availableUntilInput.value > safeUntilInput.value
        ) {
            availableUntilInput.value = "";
        }

    });

}
