package org.bank.portfolioservice.service;

import org.bank.portfolioservice.client.MarketDataClient;
import org.bank.portfolioservice.dto.request.AddAssetRequest;
import org.bank.portfolioservice.dto.request.CreatePortfolioRequest;
import org.bank.portfolioservice.dto.request.SellAssetRequest;
import org.bank.portfolioservice.dto.response.MarketAssetResponse;
import org.bank.portfolioservice.dto.response.PortfolioAssetResponse;
import org.bank.portfolioservice.dto.response.PortfolioResponse;
import org.bank.portfolioservice.entity.Portfolio;
import org.bank.portfolioservice.entity.PortfolioAsset;
import org.bank.portfolioservice.exception.*;
import org.bank.portfolioservice.mapper.PortfolioAssetMapper;
import org.bank.portfolioservice.mapper.PortfolioMapper;
import org.bank.portfolioservice.repository.PortfolioAssetRepository;
import org.bank.portfolioservice.repository.PortfolioRepository;
import org.bank.sharedevents.event.trade.TradeExecutedEvent;
import org.bank.sharedevents.event.trade.TradeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PortfolioServiceTest {

    @Mock private PortfolioRepository portfolioRepository;
    @Mock private PortfolioAssetRepository portfolioAssetRepository;
    @Mock private PortfolioMapper portfolioMapper;
    @Mock private PortfolioAssetMapper portfolioAssetMapper;
    @Mock private MarketDataClient marketDataClient;

    @InjectMocks private PortfolioService portfolioService;

    private Portfolio portfolio;
    private PortfolioAsset asset;
    private final UUID accountId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        portfolio = Portfolio.builder()
                .id(UUID.randomUUID())
                .userId("user-1")
                .name("My Portfolio")
                .totalValue(BigDecimal.ZERO)
                .createdAt(Instant.now())
                .build();

        asset = PortfolioAsset.builder()
                .id(UUID.randomUUID())
                .portfolio(portfolio)
                .symbol("AAPL")
                .quantity(new BigDecimal("10"))
                .averagePrice(new BigDecimal("150.00"))
                .createdAt(Instant.now())
                .build();
    }

    private TradeExecutedEvent buildEvent(String symbol, TradeType type,
                                          BigDecimal quantity, BigDecimal price) {
        return new TradeExecutedEvent(
                UUID.randomUUID(),
                "user-1",
                accountId,
                symbol,
                quantity,
                price,
                type,
                price,
                Instant.now()
        );
    }



    @Test
    void createPortfolio_shouldCreateSuccessfully() {
        CreatePortfolioRequest request = new CreatePortfolioRequest("My Portfolio");
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.empty());
        when(portfolioRepository.save(any(Portfolio.class))).thenReturn(portfolio);
        when(portfolioMapper.toResponse(portfolio)).thenReturn(
                new PortfolioResponse(portfolio.getId(), "user-1", "My Portfolio",
                        BigDecimal.ZERO, portfolio.getCreatedAt()));

        PortfolioResponse response = portfolioService.createPortfolio("user-1", request);

        assertNotNull(response);
        assertEquals("My Portfolio", response.name());
        verify(portfolioRepository).save(any(Portfolio.class));
    }

    @Test
    void createPortfolio_shouldThrowWhenAlreadyExists() {
        CreatePortfolioRequest request = new CreatePortfolioRequest("My Portfolio");
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.of(portfolio));

        assertThrows(PortfolioAlreadyExistsException.class,
                () -> portfolioService.createPortfolio("user-1", request));
        verify(portfolioRepository, never()).save(any());
    }



    @Test
    void getMyPortfolio_shouldReturnPortfolio() {
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.of(portfolio));
        when(portfolioMapper.toResponse(portfolio)).thenReturn(
                new PortfolioResponse(portfolio.getId(), "user-1", "My Portfolio",
                        BigDecimal.ZERO, portfolio.getCreatedAt()));

        PortfolioResponse response = portfolioService.getMyPortfolio("user-1");

        assertEquals("user-1", response.userId());
    }

    @Test
    void getMyPortfolio_shouldThrowWhenNotFound() {
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.empty());

        assertThrows(PortfolioNotFoundException.class,
                () -> portfolioService.getMyPortfolio("user-1"));
    }



    @Test
    void addAsset_shouldAddSuccessfully() {
        AddAssetRequest request = new AddAssetRequest("aapl", new BigDecimal("5"), new BigDecimal("160.00"));
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.of(portfolio));
        when(portfolioAssetRepository.findByPortfolioIdAndSymbol(portfolio.getId(), "AAPL"))
                .thenReturn(Optional.empty());
        when(portfolioAssetRepository.save(any(PortfolioAsset.class))).thenAnswer(inv -> inv.getArgument(0));
        when(portfolioAssetMapper.toResponse(any(PortfolioAsset.class))).thenReturn(
                new PortfolioAssetResponse(UUID.randomUUID(), "AAPL", new BigDecimal("5"), new BigDecimal("160.00")));

        PortfolioAssetResponse response = portfolioService.addAsset("user-1", request);

        assertEquals("AAPL", response.symbol());
        verify(portfolioAssetRepository).save(any(PortfolioAsset.class));
    }

    @Test
    void addAsset_shouldThrowWhenQuantityInvalid() {
        AddAssetRequest request = new AddAssetRequest("AAPL", BigDecimal.ZERO, new BigDecimal("160.00"));
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.of(portfolio));

        assertThrows(InvalidQuantityException.class,
                () -> portfolioService.addAsset("user-1", request));
    }

    @Test
    void addAsset_shouldThrowWhenAveragePriceInvalid() {
        AddAssetRequest request = new AddAssetRequest("AAPL", new BigDecimal("5"), BigDecimal.ZERO);
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.of(portfolio));

        assertThrows(InvalidQuantityException.class,
                () -> portfolioService.addAsset("user-1", request));
    }

    @Test
    void addAsset_shouldThrowWhenAssetAlreadyExists() {
        AddAssetRequest request = new AddAssetRequest("AAPL", new BigDecimal("5"), new BigDecimal("160.00"));
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.of(portfolio));
        when(portfolioAssetRepository.findByPortfolioIdAndSymbol(portfolio.getId(), "AAPL"))
                .thenReturn(Optional.of(asset));

        assertThrows(AssetAlreadyExistsException.class,
                () -> portfolioService.addAsset("user-1", request));
    }

    @Test
    void addAsset_shouldThrowWhenPortfolioNotFound() {
        AddAssetRequest request = new AddAssetRequest("AAPL", new BigDecimal("5"), new BigDecimal("160.00"));
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.empty());

        assertThrows(PortfolioAssetNotFoundException.class,
                () -> portfolioService.addAsset("user-1", request));
    }


    @Test
    void getAssets_shouldReturnList() {
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.of(portfolio));
        when(portfolioAssetRepository.findByPortfolioId(portfolio.getId())).thenReturn(List.of(asset));
        when(portfolioAssetMapper.toResponse(asset)).thenReturn(
                new PortfolioAssetResponse(asset.getId(), "AAPL", new BigDecimal("10"), new BigDecimal("150.00")));

        List<PortfolioAssetResponse> result = portfolioService.getAssets("user-1");

        assertEquals(1, result.size());
        assertEquals("AAPL", result.get(0).symbol());
    }


    @Test
    void processTradeEvent_buyExistingAsset_shouldUpdateAveragePrice() {
        TradeExecutedEvent event = buildEvent("AAPL", TradeType.BUY,
                new BigDecimal("10"), new BigDecimal("200.00"));
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.of(portfolio));
        when(portfolioAssetRepository.findByPortfolioIdAndSymbol(portfolio.getId(), "AAPL"))
                .thenReturn(Optional.of(asset));

        portfolioService.processTradeEvent(event);

        // (10*150 + 10*200) / 20 = 175
        assertEquals(new BigDecimal("175.00"), asset.getAveragePrice());
        assertEquals(new BigDecimal("20"), asset.getQuantity());
        verify(portfolioAssetRepository).save(asset);
    }

    @Test
    void processTradeEvent_buyNewAsset_shouldCreateAsset() {
        TradeExecutedEvent event = buildEvent("MSFT", TradeType.BUY,
                new BigDecimal("5"), new BigDecimal("300.00"));
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.of(portfolio));
        when(portfolioAssetRepository.findByPortfolioIdAndSymbol(portfolio.getId(), "MSFT"))
                .thenReturn(Optional.empty());

        portfolioService.processTradeEvent(event);

        verify(portfolioAssetRepository).save(argThat(a ->
                a.getSymbol().equals("MSFT") &&
                        a.getQuantity().equals(new BigDecimal("5")) &&
                        a.getAveragePrice().equals(new BigDecimal("300.00"))));
    }

    @Test
    void processTradeEvent_sellPartial_shouldReduceQuantity() {
        TradeExecutedEvent event = buildEvent("AAPL", TradeType.SELL,
                new BigDecimal("4"), new BigDecimal("180.00"));
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.of(portfolio));
        when(portfolioAssetRepository.findByPortfolioIdAndSymbol(portfolio.getId(), "AAPL"))
                .thenReturn(Optional.of(asset));

        portfolioService.processTradeEvent(event);

        assertEquals(new BigDecimal("6"), asset.getQuantity());
        verify(portfolioAssetRepository).save(asset);
        verify(portfolioAssetRepository, never()).delete(any());
    }

    @Test
    void processTradeEvent_sellAll_shouldDeleteAsset() {
        TradeExecutedEvent event = buildEvent("AAPL", TradeType.SELL,
                new BigDecimal("10"), new BigDecimal("180.00"));
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.of(portfolio));
        when(portfolioAssetRepository.findByPortfolioIdAndSymbol(portfolio.getId(), "AAPL"))
                .thenReturn(Optional.of(asset));

        portfolioService.processTradeEvent(event);

        verify(portfolioAssetRepository).delete(asset);
    }

    @Test
    void processTradeEvent_sellInsufficient_shouldThrow() {
        TradeExecutedEvent event = buildEvent("AAPL", TradeType.SELL,
                new BigDecimal("999"), new BigDecimal("180.00"));
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.of(portfolio));
        when(portfolioAssetRepository.findByPortfolioIdAndSymbol(portfolio.getId(), "AAPL"))
                .thenReturn(Optional.of(asset));

        assertThrows(InsufficientAssetQuantityException.class,
                () -> portfolioService.processTradeEvent(event));
    }

    @Test
    void processTradeEvent_sellAssetNotFound_shouldThrow() {
        TradeExecutedEvent event = buildEvent("MSFT", TradeType.SELL,
                new BigDecimal("1"), new BigDecimal("180.00"));
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.of(portfolio));
        when(portfolioAssetRepository.findByPortfolioIdAndSymbol(portfolio.getId(), "MSFT"))
                .thenReturn(Optional.empty());

        assertThrows(PortfolioNotFoundException.class,
                () -> portfolioService.processTradeEvent(event));
    }

    @Test
    void processTradeEvent_portfolioNotFound_shouldThrow() {
        TradeExecutedEvent event = buildEvent("AAPL", TradeType.BUY,
                new BigDecimal("1"), new BigDecimal("180.00"));
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.empty());

        assertThrows(PortfolioNotFoundException.class,
                () -> portfolioService.processTradeEvent(event));
    }



    @Test
    void calculatePortfolioValue_shouldComputeTotal() {
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.of(portfolio));
        when(portfolioAssetRepository.findByPortfolioId(portfolio.getId())).thenReturn(List.of(asset));
        when(marketDataClient.getMarketAsset("AAPL")).thenReturn(
                new MarketAssetResponse(UUID.randomUUID(), "AAPL", "Apple",
                        new BigDecimal("200.00"), "USD", Instant.now()));

        BigDecimal total = portfolioService.calculatePortfolioValue("user-1");

        assertEquals(new BigDecimal("2000.00"), total);
        assertEquals(new BigDecimal("2000.00"), portfolio.getTotalValue());
        verify(portfolioRepository).save(portfolio);
    }

    @Test
    void calculatePortfolioValue_shouldThrowWhenPortfolioNotFound() {
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.empty());

        assertThrows(PortfolioNotFoundException.class,
                () -> portfolioService.calculatePortfolioValue("user-1"));
    }



    @Test
    void sellAsset_shouldReduceQuantity() {
        SellAssetRequest request = new SellAssetRequest("aapl", new BigDecimal("3"));
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.of(portfolio));
        when(portfolioAssetRepository.findByPortfolioIdAndSymbol(portfolio.getId(), "AAPL"))
                .thenReturn(Optional.of(asset));

        portfolioService.sellAsset("user-1", request);

        assertEquals(new BigDecimal("7"), asset.getQuantity());
        verify(portfolioAssetRepository).save(asset);
    }

    @Test
    void sellAsset_shouldDeleteWhenQuantityReachesZero() {
        SellAssetRequest request = new SellAssetRequest("AAPL", new BigDecimal("10"));
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.of(portfolio));
        when(portfolioAssetRepository.findByPortfolioIdAndSymbol(portfolio.getId(), "AAPL"))
                .thenReturn(Optional.of(asset));

        portfolioService.sellAsset("user-1", request);

        verify(portfolioAssetRepository).delete(asset);
    }

    @Test
    void sellAsset_shouldThrowWhenQuantityTooHigh() {
        SellAssetRequest request = new SellAssetRequest("AAPL", new BigDecimal("999"));
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.of(portfolio));
        when(portfolioAssetRepository.findByPortfolioIdAndSymbol(portfolio.getId(), "AAPL"))
                .thenReturn(Optional.of(asset));

        assertThrows(InvalidQuantityException.class,
                () -> portfolioService.sellAsset("user-1", request));
    }

    @Test
    void sellAsset_shouldThrowWhenPortfolioNotFound() {
        SellAssetRequest request = new SellAssetRequest("AAPL", new BigDecimal("3"));
        when(portfolioRepository.findByUserId("user-1")).thenReturn(Optional.empty());

        assertThrows(PortfolioNotFoundException.class,
                () -> portfolioService.sellAsset("user-1", request));
    }
}