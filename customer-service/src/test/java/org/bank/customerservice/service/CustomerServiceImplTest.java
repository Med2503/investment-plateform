package org.bank.customerservice.service;

import org.bank.customerservice.dto.request.CreateCustomerRequest;
import org.bank.customerservice.dto.response.CustomerResponse;
import org.bank.customerservice.entity.Customer;
import org.bank.customerservice.exception.CustomerAlreadyExistException;
import org.bank.customerservice.exception.CustomerNotFoundException;
import org.bank.customerservice.mapper.CustomerMapper;
import org.bank.customerservice.repository.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceImplTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private CustomerMapper customerMapper;

    @InjectMocks
    private CustomerServiceImpl customerService;

    private CreateCustomerRequest request;
    private Customer customer;
    private CustomerResponse response;

    @BeforeEach
    void setUp() {
        request = CreateCustomerRequest.builder()
                .firstName("John")
                .lastName("Doe")
                .email("john.doe@example.com")
                .phoneNumber("+33123456789")
                .dateOfBirth(LocalDate.of(1990, 1, 1))
                .nationality("French")
                .address("123 Main St")
                .city("Paris")
                .country("France")
                .build();

        customer = Customer.builder()
                .id(1L)
                .userId(100L)
                .firstName("John")
                .lastName("Doe")
                .email("john.doe@example.com")
                .phoneNumber("+33123456789")
                .dateOfBirth(LocalDate.of(1990, 1, 1))
                .nationality("French")
                .address("123 Main St")
                .city("Paris")
                .country("France")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        response = CustomerResponse.builder()
                .id(1L)
                .userId(100L)
                .firstName("John")
                .lastName("Doe")
                .email("john.doe@example.com")
                .phoneNumber("+33123456789")
                .dateOfBirth(LocalDate.of(1990, 1, 1))
                .nationality("French")
                .address("123 Main St")
                .city("Paris")
                .country("France")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("createCustomer - should create customer successfully")
    void createCustomer_shouldCreateCustomer() {
        when(customerRepository.existsByUserId(100L)).thenReturn(false);
        when(customerMapper.toEntity(request, 100L)).thenReturn(customer);
        when(customerRepository.save(customer)).thenReturn(customer);
        when(customerMapper.toResponse(customer)).thenReturn(response);

        CustomerResponse result = customerService.createCustomer(100L, request);

        assertThat(result).isNotNull();
        assertThat(result.getUserId()).isEqualTo(100L);
        assertThat(result.getEmail()).isEqualTo("john.doe@example.com");
        verify(customerRepository).existsByUserId(100L);
        verify(customerMapper).toEntity(request, 100L);
        verify(customerRepository).save(customer);
        verify(customerMapper).toResponse(customer);
    }

    @Test
    @DisplayName("createCustomer - should throw CustomerAlreadyExistException when userId exists")
    void createCustomer_shouldThrowWhenCustomerExists() {
        when(customerRepository.existsByUserId(100L)).thenReturn(true);

        assertThatThrownBy(() -> customerService.createCustomer(100L, request))
                .isInstanceOf(CustomerAlreadyExistException.class)
                .hasMessage("Customer exits for this userId");

        verify(customerRepository).existsByUserId(100L);
        verify(customerMapper, never()).toEntity(any(), any());
        verify(customerRepository, never()).save(any());
    }

    @Test
    @DisplayName("getByUserId - should return customer when found")
    void getByUserId_shouldReturnCustomer() {
        when(customerRepository.findByUserId(100L)).thenReturn(Optional.of(customer));
        when(customerMapper.toResponse(customer)).thenReturn(response);

        CustomerResponse result = customerService.getByUserId(100L);

        assertThat(result).isNotNull();
        assertThat(result.getUserId()).isEqualTo(100L);
        verify(customerRepository).findByUserId(100L);
    }

    @Test
    @DisplayName("getByUserId - should throw CustomerNotFoundException when not found")
    void getByUserId_shouldThrowWhenNotFound() {
        when(customerRepository.findByUserId(100L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.getByUserId(100L))
                .isInstanceOf(CustomerNotFoundException.class)
                .hasMessage("Customer not found");

        verify(customerRepository).findByUserId(100L);
        verify(customerMapper, never()).toResponse(any());
    }

    @Test
    @DisplayName("getCurrentCustomerProfile - should delegate to getByUserId")
    void getCurrentCustomerProfile_shouldReturnProfile() {
        when(customerRepository.findByUserId(100L)).thenReturn(Optional.of(customer));
        when(customerMapper.toResponse(customer)).thenReturn(response);

        CustomerResponse result = customerService.getCurrentCustomerProfile(100L);

        assertThat(result).isNotNull();
        assertThat(result.getUserId()).isEqualTo(100L);
    }

    @Test
    @DisplayName("updateCustomer - should update and return customer")
    void updateCustomer_shouldUpdateCustomer() {
        CreateCustomerRequest updateRequest = CreateCustomerRequest.builder()
                .firstName("Jane")
                .lastName("Smith")
                .email("jane.smith@example.com")
                .phoneNumber("+33987654321")
                .dateOfBirth(LocalDate.of(1995, 5, 10))
                .nationality("French")
                .address("456 New St")
                .city("Lyon")
                .country("France")
                .build();

        Customer updatedCustomer = Customer.builder()
                .id(1L)
                .userId(100L)
                .firstName("Jane")
                .lastName("Smith")
                .email("jane.smith@example.com")
                .phoneNumber("+33987654321")
                .dateOfBirth(LocalDate.of(1995, 5, 10))
                .nationality("French")
                .address("456 New St")
                .city("Lyon")
                .country("France")
                .build();

        CustomerResponse updatedResponse = CustomerResponse.builder()
                .id(1L)
                .userId(100L)
                .firstName("Jane")
                .lastName("Smith")
                .email("jane.smith@example.com")
                .build();

        when(customerRepository.findByUserId(100L)).thenReturn(Optional.of(customer));
        when(customerRepository.save(any(Customer.class))).thenReturn(updatedCustomer);
        when(customerMapper.toResponse(updatedCustomer)).thenReturn(updatedResponse);

        CustomerResponse result = customerService.updateCustomer(100L, updateRequest);

        assertThat(result).isNotNull();
        assertThat(result.getFirstName()).isEqualTo("Jane");
        assertThat(result.getLastName()).isEqualTo("Smith");
        assertThat(result.getEmail()).isEqualTo("jane.smith@example.com");

        verify(customerRepository).findByUserId(100L);
        verify(customerRepository).save(any(Customer.class));
        verify(customerMapper).toResponse(updatedCustomer);
    }

    @Test
    @DisplayName("updateCustomer - should throw CustomerNotFoundException when not found")
    void updateCustomer_shouldThrowWhenNotFound() {
        when(customerRepository.findByUserId(100L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.updateCustomer(100L, request))
                .isInstanceOf(CustomerNotFoundException.class)
                .hasMessage("Customer not found");

        verify(customerRepository, never()).save(any());
    }

    @Test
    @DisplayName("deleteCustomer - should delete customer successfully")
    void deleteCustomer_shouldDeleteCustomer() {
        when(customerRepository.findByUserId(100L)).thenReturn(Optional.of(customer));
        doNothing().when(customerRepository).delete(customer);

        customerService.deleteCustomer(100L);

        verify(customerRepository).findByUserId(100L);
        verify(customerRepository).delete(customer);
    }

    @Test
    @DisplayName("deleteCustomer - should throw CustomerNotFoundException when not found")
    void deleteCustomer_shouldThrowWhenNotFound() {
        when(customerRepository.findByUserId(100L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.deleteCustomer(100L))
                .isInstanceOf(CustomerNotFoundException.class)
                .hasMessage("Customer don't exits");

        verify(customerRepository, never()).delete(any());
    }

    @Test
    @DisplayName("searchCustomers - should return matching customers")
    void searchCustomers_shouldReturnMatchingCustomers() {
        Customer customer2 = Customer.builder()
                .id(2L)
                .userId(101L)
                .firstName("Johnny")
                .lastName("Doe")
                .email("johnny.doe@example.com")
                .build();

        CustomerResponse response2 = CustomerResponse.builder()
                .id(2L)
                .userId(101L)
                .firstName("Johnny")
                .lastName("Doe")
                .email("johnny.doe@example.com")
                .build();

        when(customerRepository.findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase("john", "john"))
                .thenReturn(List.of(customer, customer2));
        when(customerMapper.toResponse(customer)).thenReturn(response);
        when(customerMapper.toResponse(customer2)).thenReturn(response2);

        List<CustomerResponse> result = customerService.searchCustomers("john");

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getFirstName()).isEqualTo("John");
        assertThat(result.get(1).getFirstName()).isEqualTo("Johnny");

        verify(customerRepository).findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase("john", "john");
    }

    @Test
    @DisplayName("searchCustomers - should return empty list when no match")
    void searchCustomers_shouldReturnEmptyList() {
        when(customerRepository.findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase("xyz", "xyz"))
                .thenReturn(List.of());

        List<CustomerResponse> result = customerService.searchCustomers("xyz");

        assertThat(result).isEmpty();
    }
}
