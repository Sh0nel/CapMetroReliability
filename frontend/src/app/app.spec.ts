import { TestBed } from '@angular/core/testing';
import { App } from './app';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
    }).compileComponents();
  });

  it('renders the app title', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const page = fixture.nativeElement as HTMLElement;
    expect(page.querySelector('h1')?.textContent).toContain('Austin Transit Reliability Tracker');
  });

  // CapMetro's data terms require attribution, so a missing credit should fail the build.
  it('credits CapMetro as the data source in the footer', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const footer = (fixture.nativeElement as HTMLElement).querySelector('footer');
    expect(footer?.textContent).toContain(
      'Capital Metropolitan Transportation Authority (CapMetro)',
    );
    expect(footer?.textContent).toContain('not affiliated with or endorsed by CapMetro');
  });
});
