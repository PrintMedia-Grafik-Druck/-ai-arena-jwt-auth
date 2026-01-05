// --- Global Configuration ---
// Set to true to use mock data when API calls fail
// Set to false to let errors propagate (for production with real backend)
export const USE_FALLBACK = true;

// --- Utility Functions (defined globally as they don't depend on DOM elements in their definition) ---
const delay = (ms) => new Promise(resolve => setTimeout(resolve, ms));

export function showAlert(message) {
    document.getElementById('alertMessage').innerText = message;
    document.getElementById('alertModal').style.display = 'flex';
}

export function closeModal() {
    document.getElementById('alertModal').style.display = 'none';
}
