<script lang="ts">
  import { page } from '$app/stores';
  import { goto } from '$app/navigation';
  import { addressesApi } from '$lib/api/addresses.js';
  import AddressFields from '$lib/components/AddressFields.svelte';

  const userId = $derived($page.params.id!);

  let street = $state('');
  let city = $state('');
  let country = $state('');
  let zip = $state('');
  let error = $state('');

  async function submit(e: Event) {
    e.preventDefault();
    error = '';
    try {
      await addressesApi.add(userId, { street, city, country, zip });
      goto(`/users/${userId}`);
    } catch (err) {
      error = (err as Error).message;
    }
  }
</script>

<h2>Add Address</h2>

<form onsubmit={submit}>
  {#if error}<p class="error">{error}</p>{/if}

  <AddressFields bind:street bind:city bind:country bind:zip />

  <div style="display:flex;gap:.5rem;">
    <button type="submit" class="btn">Add</button>
    <a href="/users/{userId}"><button type="button" class="btn-secondary">Cancel</button></a>
  </div>
</form>
