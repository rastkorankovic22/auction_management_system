import { Component, inject } from '@angular/core';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-organizer-home',
  templateUrl: './organizer-home.html',
  styleUrl: './organizer-home.css'
})
export class OrganizerHome {
  private auth = inject(AuthService);

  fullName = this.auth.fullName();

  logout() {
    this.auth.logout();
  }
}