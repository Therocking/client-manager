<script lang="ts">
  import { countriesApi, type PostalPlace } from '$lib/api/countries.js';

  let {
    street = $bindable(''),
    city = $bindable(''),
    country = $bindable(''),
    zip = $bindable(''),
  }: { street: string; city: string; country: string; zip: string } = $props();

  let countryHint = $state('');
  let countryMsg = $state('');
  let zipMsg = $state('');
  let places = $state<PostalPlace[]>([]);

  // Incremented on every country/zip change so older responses are ignored.
  let countrySeq = 0;
  let postalSeq = 0;
  let lastAutofill = '';

  const isIso = (v: string) => /^[A-Za-z]{2}$/.test(v);
  const isPostal = (v: string) => /^[A-Za-z0-9 -]{1,10}$/.test(v);

  async function lookupCountry() {
    const seq = ++countrySeq;
    countryHint = '';
    countryMsg = '';
    const code = country.trim();
    if (!isIso(code)) return;
    try {
      const c = await countriesApi.get(code);
      if (seq !== countrySeq) return;
      countryHint = [c.name, c.capitalCity, c.currencyCode].filter(Boolean).join(' · ');
    } catch (e) {
      if (seq !== countrySeq) return;
      countryMsg = (e as Error).message;
    }
  }

  async function lookupPostal() {
    const seq = ++postalSeq;
    zipMsg = '';
    places = [];
    const code = country.trim();
    const postal = zip.trim();
    if (!isIso(code) || !isPostal(postal)) return;
    try {
      const info = await countriesApi.postalCode(code, postal);
      if (seq !== postalSeq) return;
      places = info.places;
      if (places.length === 1 && (city === '' || city === lastAutofill)) {
        city = lastAutofill = places[0].name;
      }
    } catch (e) {
      if (seq !== postalSeq) return;
      zipMsg = (e as Error).message;
    }
  }

  function onCountryChange() {
    lookupCountry();
    lookupPostal();
  }
</script>

<label>Street<input bind:value={street} required /></label>

<label>
  Country
  <input bind:value={country} onchange={onCountryChange} placeholder="US" required />
</label>
<small>Enter a 2-letter country code (e.g. US) to enable lookups.</small>
<div role="status" aria-live="polite">
  {#if countryHint}<small>{countryHint}</small>{/if}
  {#if countryMsg}<small class="error">{countryMsg}</small>{/if}
</div>

<label>ZIP<input bind:value={zip} onchange={lookupPostal} required /></label>
<div role="status" aria-live="polite">
  {#if zipMsg}<small class="error">{zipMsg}</small>{/if}
</div>

<label>City<input bind:value={city} oninput={() => (lastAutofill = "")} list="address-city-places" required /></label>
<datalist id="address-city-places">
  {#each places as p}
    <option value={p.name} label={p.state}></option>
  {/each}
</datalist>
