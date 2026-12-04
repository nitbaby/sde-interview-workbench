import { useState, type ChangeEvent, type FormEvent } from 'react';
import { ApiError } from './api';
import { useCreateTrip } from './useTrips';
import { validateTrip, type FieldErrors, type TripFormValues } from './validation';

const EMPTY: TripFormValues = { destination: '', startDate: '', nights: '', travellers: '' };

export function TripForm() {
  const [values, setValues] = useState<TripFormValues>(EMPTY);
  const [errors, setErrors] = useState<FieldErrors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const create = useCreateTrip();

  const onChange = (e: ChangeEvent<HTMLInputElement>) =>
    setValues((v) => ({ ...v, [e.target.name]: e.target.value }));

  function onSubmit(e: FormEvent) {
    e.preventDefault();
    /*
     * TODO 2 (create form):
     *  a) run validateTrip(values); if there are errors: setErrors(...) and RETURN without calling the API
     *  b) otherwise setErrors({}), setFormError(null) and call
     *       create.mutate({ destination: values.destination.trim(), startDate: values.startDate,
     *                       nights: Number(values.nights), travellers: Number(values.travellers) }, { onSuccess, onError })
     *  c) onSuccess: reset the form (setValues(EMPTY))
     *  d) onError:   if it is an ApiError with status 422, show its `errors` map next to the matching fields
     *                (setErrors(err.errors)); any other failure -> setFormError('Could not save trip: ' + err.message)
     *  e) (nice to have) disable the button while create.isPending
     */
    void ApiError; void setErrors; void setFormError; void create; void validateTrip; void setValues; // remove once used
  }

  const field = (name: keyof TripFormValues, label: string, type = 'text') => (
    <div>
      <label>
        {label}
        <input
          name={name}
          type={type}
          value={values[name]}
          onChange={onChange}
          aria-invalid={errors[name] ? true : undefined}
          aria-describedby={errors[name] ? `${name}-error` : undefined}
        />
      </label>
      {errors[name] && <p id={`${name}-error`} role="alert" className="error">{errors[name]}</p>}
    </div>
  );

  return (
    <form onSubmit={onSubmit} noValidate aria-label="Add trip">
      <h2>Add a trip</h2>
      {field('destination', 'Destination')}
      {field('startDate', 'Start date', 'date')}
      {field('nights', 'Nights', 'number')}
      {field('travellers', 'Travellers', 'number')}
      {formError && <p role="alert" className="error">{formError}</p>}
      <button type="submit">Add trip</button>
    </form>
  );
}
