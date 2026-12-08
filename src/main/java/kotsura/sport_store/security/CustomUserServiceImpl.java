package kotsura.sport_store.security;

import kotsura.sport_store.users.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor // нада шоб не писать конструктор
public class CustomUserServiceImpl implements UserDetailsService {

    private final UserRepository repository;

    // НАДО РАЗОБРАТЬ И ЗАКОНСПЕКТИТЬ
    @Override
    public CustomUserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return repository.findByEmail(username).map(CustomUserDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException(username));
    }
}
