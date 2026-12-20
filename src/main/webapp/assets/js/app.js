// Confirmation avant les actions sensibles : <form data-confirmation="Message ?">.
// Fichier externe (et non onclick="...") : la Content-Security-Policy interdit les scripts inline.
document.addEventListener('submit', function (evenement) {
    var message = evenement.target.getAttribute('data-confirmation');
    if (message && !window.confirm(message)) {
        evenement.preventDefault();
    }
});
