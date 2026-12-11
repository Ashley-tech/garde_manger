import UIKit

class ViewController: UIViewController {

override func viewDidAppear(_ animated: Bool) {
    super.viewDidAppear(animated)
    if SessionManager.shared.isConnected {
        showDashboard()
    } else {
        showLogin()
    }
}
private func showLogin() {
    let storyboard = UIStoryboard(name: "Main", bundle: nil)
    let controller = storyboard.instantiateViewController(
        withIdentifier: "LoginViewController"
    )
    navigationController?.setViewControllers(
        [controller],
        animated: false
    )
}
private func showDashboard() {
    let storyboard = UIStoryboard(name: "Main", bundle: nil)
    let controller = storyboard.instantiateViewController(
        withIdentifier: "DashboardViewController"
    )
    navigationController?.setViewControllers(
        [controller],
        animated: false
    )
}

}
