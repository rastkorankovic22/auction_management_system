import { Component, inject } from '@angular/core';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-admin-home',
  templateUrl: './admin-home.html',
  styleUrl: './admin-home.css'
})
export class AdminHome {
  private auth = inject(AuthService);

  fullName = this.auth.fullName();

  logout() {
    this.auth.logout();
  }
}