
const ASSIGNMENTS_URL =
    "http://localhost:8080/AssignmentService/volunteerAssignments";

const DONATION_URL =
    "http://localhost:8080/DonationService/getDonationDetails";

const VOLUNTEER_PROFILE_URL =
    "http://localhost:8080/VolunteerService/volunteerProfile";

const SUBMIT_URL =
    "http://localhost:8080/DistributionService/submitDistributionReport";


// Form elements
const assignmentId = document.getElementById("assignmentId");

const foodName = document.getElementById("foodName");
const assignedQuantity = document.getElementById("assignedQuantity");

const collectedQuantity = document.getElementById("collectedQuantity");
const distributedQuantity = document.getElementById("distributedQuantity");
const remainingQuantity = document.getElementById("remainingQuantity");

const collectionDate = document.getElementById("collectionDate");
const distributionDate = document.getElementById("distributionDate");

const proofFile = document.getElementById("proofFile");

const distributionForm =
    document.getElementById("distributionForm");

const distributionMessage =
    document.getElementById("distributionMessage");

let selectedAssignedQuantity = 0;
let loadingDonation = false;


// Get login token
function getToken() {

    return sessionStorage.getItem("token") ||
           localStorage.getItem("token");
}


// Display messages
function showMessage(message, success = false) {

    distributionMessage.style.color =
        success ? "#285c37" : "#b42318";

    distributionMessage.innerText = message;
}


// Load logged-in volunteer name
async function loadVolunteerName() {

    const volunteerName =
        document.getElementById("volunteerName");

    if (!volunteerName) {
        console.error("Volunteer name element not found.");
        return;
    }

    const token = getToken();

    if (!token) {
        volunteerName.innerText = "Please login";
        return;
    }

    try {

        const response = await fetch(VOLUNTEER_PROFILE_URL, {
            method: "GET",
            headers: {
                "Authorization": "Bearer " + token
            }
        });

        const data = await response.json();

        if (!response.ok || data.status !== "success") {
            throw new Error(
                data.message || "Unable to load volunteer profile."
            );
        }

        volunteerName.innerText =
            data.fullName || "Volunteer";
            const initialsElement =
    document.getElementById("volunteerInitials");

if (initialsElement) {
    initialsElement.innerText =
        (data.fullName || "V")
        .split(" ")
        .map(name => name.charAt(0))
        .join("")
        .substring(0, 2)
        .toUpperCase();
}

    } catch (error) {

        console.error("Volunteer profile error:", error);

        volunteerName.innerText = "Volunteer";
    }
}


// Load real volunteer assignments
async function loadAssignments() {

    const token = getToken();

    if (!token) {

        showMessage("Please login first.");

        assignmentId.disabled = true;

        return;
    }

    try {

        const response = await fetch(ASSIGNMENTS_URL, {
            method: "GET",
            headers: {
                "Authorization": "Bearer " + token
            }
        });

        const data = await response.json();

        if (!response.ok || data.status !== "success") {

            throw new Error(
                data.message || "Unable to load assignments."
            );
        }

        // Remove demo options
        assignmentId.innerHTML =
            '<option value="">Select Assignment</option>';

        // Only completed distributions
        const availableAssignments = data.assignments.filter(item => {

            const status =
                (item.distributionStatus || "").toUpperCase();

            return status === "DISTRIBUTED" ||
                   status === "COMPLETED";
        });

        if (availableAssignments.length === 0) {

            showMessage(
                "No completed distribution assignments are available for reporting."
            );

            return;
        }

        availableAssignments.forEach(item => {

            const option = document.createElement("option");

            option.value = item.assignmentId;

            option.textContent =
                "#" + item.assignmentId +
                " - Donation #" + item.donationId;

            option.dataset.donationId = item.donationId;

            assignmentId.appendChild(option);
        });

        showMessage(
            "Your completed distribution assignments have been loaded.",
            true
        );

    } catch (error) {

        console.error("Assignment loading error:", error);

        showMessage(error.message);
    }
}


// Retrieve actual donation information
async function loadDonationDetails() {

    const token = getToken();

    const option =
        assignmentId.options[assignmentId.selectedIndex];

    foodName.value = "";
    assignedQuantity.value = "";

    selectedAssignedQuantity = 0;

    collectedQuantity.value = "";
    distributedQuantity.value = "";
    remainingQuantity.value = "";

    if (!assignmentId.value || !option.dataset.donationId) {
        return;
    }

    loadingDonation = true;

    try {

        showMessage("Loading donation information...");

        const donationId = option.dataset.donationId;

        const response = await fetch(
            DONATION_URL + "?donationId=" +
            encodeURIComponent(donationId),
            {
                method: "GET",
                headers: {
                    "Authorization": "Bearer " + token
                }
            }
        );

        const data = await response.json();

        if (!response.ok || data.status !== "success") {

            throw new Error(
                data.message ||
                "Unable to load donation information."
            );
        }

        const donation = data.donation;

        foodName.value = donation.foodName || "";

        selectedAssignedQuantity =
            Number(donation.quantity);

        const unit = donation.unit || "";

        assignedQuantity.value =
            selectedAssignedQuantity + " " + unit;

        showMessage(
            "Donation information loaded successfully.",
            true
        );

    } catch (error) {

        console.error("Donation details error:", error);

        showMessage(error.message);

    } finally {

        loadingDonation = false;
    }
}


// Assignment selection
assignmentId.addEventListener(
    "change",
    loadDonationDetails
);


// Calculate remaining quantity
function calculateRemaining() {

    const collected =
        Number(collectedQuantity.value);

    const distributed =
        Number(distributedQuantity.value);

    if (
        collectedQuantity.value === "" ||
        distributedQuantity.value === ""
    ) {

        remainingQuantity.value = "";

        return;
    }

    if (distributed > collected) {

        remainingQuantity.value = "";

        return;
    }

    remainingQuantity.value =
        (collected - distributed).toFixed(2);
}


collectedQuantity.addEventListener(
    "input",
    calculateRemaining
);

distributedQuantity.addEventListener(
    "input",
    calculateRemaining
);


// Submit actual distribution report
distributionForm.addEventListener(
    "submit",
    async function (event) {

        event.preventDefault();

        showMessage("");

        const token = getToken();

        if (!token) {

            showMessage("Please login first.");

            return;
        }

        if (!assignmentId.value) {

            showMessage("Please select an assignment.");

            return;
        }

        if (
            loadingDonation ||
            selectedAssignedQuantity <= 0
        ) {

            showMessage(
                "Please wait until donation information is loaded."
            );

            return;
        }

        const collected =
            Number(collectedQuantity.value);

        const distributed =
            Number(distributedQuantity.value);

        if (
            !Number.isFinite(collected) ||
            !Number.isFinite(distributed) ||
            collected <= 0 ||
            distributed < 0
        ) {

            showMessage("Please enter valid food quantities.");

            return;
        }

        if (distributed > collected) {

            showMessage(
                "Distributed quantity cannot exceed collected quantity."
            );

            return;
        }

        if (collected > selectedAssignedQuantity) {

            showMessage(
                "Collected quantity cannot exceed the assigned quantity."
            );

            return;
        }

        if (
            !collectionDate.value ||
            !distributionDate.value
        ) {

            showMessage(
                "Please enter both collection and distribution dates."
            );

            return;
        }

        const collectedAt =
            new Date(collectionDate.value);

        const distributedAt =
            new Date(distributionDate.value);

        if (distributedAt < collectedAt) {

            showMessage(
                "Distribution time cannot be earlier than collection time."
            );

            return;
        }

        const location =
            document.getElementById(
                "distributionLocation"
            ).value.trim();

        if (!location) {

            showMessage(
                "Please enter the distribution location."
            );

            return;
        }


        // Validate proof file
        if (proofFile.files.length > 0) {

            const file = proofFile.files[0];

            const allowedTypes = [
                "image/jpeg",
                "image/png",
                "image/webp",
                "application/pdf"
            ];

            if (!allowedTypes.includes(file.type)) {

                showMessage(
                    "Please upload a JPG, PNG, WEBP or PDF file."
                );

                return;
            }

            if (file.size > 5 * 1024 * 1024) {

                showMessage(
                    "Proof file must be smaller than 5 MB."
                );

                return;
            }
        }


        // Prepare multipart form data
        const formData = new FormData();

        formData.append(
            "assignmentId",
            assignmentId.value
        );

        formData.append(
            "collectedQuantity",
            collected
        );

        formData.append(
            "distributedQuantity",
            distributed
        );

        formData.append(
            "collectionDate",
            collectionDate.value
        );

        formData.append(
            "distributionDate",
            distributionDate.value
        );

        formData.append(
            "distributionLocation",
            location
        );

        formData.append(
            "distributionRemarks",
            document.getElementById(
                "distributionRemarks"
            ).value
        );

        if (proofFile.files.length > 0) {

            formData.append(
                "proofFile",
                proofFile.files[0]
            );
        }


        // Disable submit button
        const submitButton =
            distributionForm.querySelector(
                'button[type="submit"]'
            );

        submitButton.disabled = true;

        submitButton.innerText = "Submitting...";


        try {

            const response = await fetch(SUBMIT_URL, {

                method: "POST",

                headers: {
                    "Authorization": "Bearer " + token
                },

                body: formData
            });

            const result = await response.json();

            if (
                !response.ok ||
                result.status !== "success"
            ) {

                throw new Error(
                    result.message ||
                    "Unable to submit distribution report."
                );
            }

            distributionForm.reset();

            foodName.value = "";
            assignedQuantity.value = "";
            remainingQuantity.value = "";

            selectedAssignedQuantity = 0;

            showMessage(
                result.message +
                " Report ID: " + result.reportId,
                true
            );

        } catch (error) {

            console.error(
                "Report submission error:",
                error
            );

            showMessage(error.message);

        } finally {

            submitButton.disabled = false;

            submitButton.innerText = "Submit Report";
        }
    }
);


// Reset form
distributionForm.addEventListener("reset", function () {

    setTimeout(function () {

        foodName.value = "";
        assignedQuantity.value = "";
        remainingQuantity.value = "";

        selectedAssignedQuantity = 0;

        distributionMessage.innerText = "";

    }, 0);

});


// Load information when page opens
loadVolunteerName();
loadAssignments();
