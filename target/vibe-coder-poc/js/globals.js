// --- Utility Functions (defined globally as they don't depend on DOM elements in their definition) ---
const delay = (ms) => new Promise(resolve => setTimeout(resolve, ms));

export function showAlert(message) {
    document.getElementById('alertMessage').innerText = message;
    document.getElementById('alertModal').style.display = 'flex'; 
}

export function closeModal() {
    document.getElementById('alertModal').style.display = 'none';
}
