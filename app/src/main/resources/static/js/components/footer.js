function renderFooter() {
  const footer = document.getElementById("footer");
  if (!footer) return;

  footer.innerHTML = `
    <footer class="footer">
      <div class="footer-container">
        <div class="footer-logo">
          <img src="/assets/images/logo/logo.png" alt="Hospital CMS Logo">
          <p>&copy; Copyright 2026. All Rights Reserved by Hospital CMS.</p>
        </div>

        <div class="footer-links">
          <div class="footer-column">
            <h4>Company</h4>
            <a href="#about">About</a>
            <a href="#careers">Careers</a>
            <a href="#press">Press</a>
          </div>

          <div class="footer-column">
            <h4>Support</h4>
            <a href="#account">Account</a>
            <a href="#help-center">Help Center</a>
            <a href="#contact">Contact Us</a>
          </div>

          <div class="footer-column">
            <h4>Legals</h4>
            <a href="#terms">Terms &amp; Conditions</a>
            <a href="#privacy">Privacy Policy</a>
            <a href="#licensing">Licensing</a>
          </div>
        </div>
      </div>
    </footer>
  `;
}

renderFooter();
